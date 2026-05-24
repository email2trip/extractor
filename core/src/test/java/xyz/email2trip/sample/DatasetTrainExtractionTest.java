package xyz.email2trip.sample;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.Assumptions;
import xyz.email2trip.model.TrainExtractionResult;
import xyz.email2trip.pipeline.TrainExtractionService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public class DatasetTrainExtractionTest {

    private static final Path RAW_EMAIL_DIRECTORY = Path.of("../../dataset/data/raw");
    private static final Path DATASET_CSV_PATH = Path.of("../../dataset/data/structured/dataset.csv");
    private static final Set<String> SUPPORTED_TRAIN_TYPES = Set.of(
            "train_confirmation", "train_boarding_pass", "train_ticket", "train_delay_update", "train_cancellation");
    private static final String SINGLE_EMAIL_PROPERTY = "dataset.rawFilename";

    @Test
    public void extractExpectedTrainEntitiesFromSelectedDatasetEmail() throws IOException {
        String rawFilename = System.getProperty(SINGLE_EMAIL_PROPERTY);
        Assumptions.assumeTrue(rawFilename != null && !rawFilename.isBlank(),
                "Set -D%s=train_001.eml to run a single dataset email.".formatted(SINGLE_EMAIL_PROPERTY));
        Map<String, ExpectedTrainExtraction> expectedByFile = loadExpectedExtractions();
        ExpectedTrainExtraction expected = expectedByFile.get(rawFilename);
        Assertions.assertNotNull(expected,
                "No supported train dataset row found for raw_filename='%s'.".formatted(rawFilename));
        assertEmailMatchesDataset(rawFilename, expected);
    }

    @TestFactory
    public Stream<DynamicTest> extractExpectedTrainEntitiesFromAllDatasetEmails() throws IOException {
        Map<String, ExpectedTrainExtraction> expectedByFile = loadExpectedExtractions();
        return expectedByFile.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> DynamicTest.dynamicTest(entry.getKey(),
                        () -> assertEmailMatchesDataset(entry.getKey(), entry.getValue())));
    }

	private static void assertEmailMatchesDataset(String rawFilename, ExpectedTrainExtraction expected) {
		TrainExtractionResult actual = TrainExtractionService.extractFromEml(RAW_EMAIL_DIRECTORY.resolve(rawFilename)).extraction();
		Assertions.assertAll(rawFilename,
				() -> Assertions.assertEquals(expected.bookingCode(), actual.bookingCode()),
                () -> Assertions.assertEquals(expected.passenger(), actual.passenger()),
                () -> Assertions.assertFalse(actual.segments().isEmpty(), "No train segments extracted"),
				() -> assertSegmentsEqualExpected(expected.segments(), actual.segments()));
	}

	private static void assertSegmentsEqualExpected(List<ExpectedSegment> expected, List<TrainExtractionResult.TrainSegment> actual) {
		List<ExpectedSegment> normalizedActual = actual.stream()
				.map(segment -> new ExpectedSegment(
						segment.trainNumber(),
                        segment.originStation(),
                        segment.destinationStation(),
						segment.departureDate(),
						segment.departureTime(),
						null))
				.toList();
        List<ExpectedSegment> expectedMvp = expected.stream()
                .map(segment -> new ExpectedSegment(
                        segment.trainNumber(),
                        segment.originStation(),
                        segment.destinationStation(),
                        segment.departureDate(),
						segment.departureTime(),
						null))
				.toList();
		Assertions.assertEquals(expectedMvp, normalizedActual);
	}

    private static Map<String, ExpectedTrainExtraction> loadExpectedExtractions() throws IOException {
        List<String> lines = Files.readAllLines(DATASET_CSV_PATH);
        Assertions.assertFalse(lines.isEmpty(), "Structured dataset CSV is empty: " + DATASET_CSV_PATH);
        Map<String, Integer> headerIndexes = parseHeaderIndexes(lines.getFirst());
        Map<String, ExpectedTrainExtractionBuilder> builders = new LinkedHashMap<>();
        for (int lineNumber = 2; lineNumber <= lines.size(); lineNumber++) {
            String line = lines.get(lineNumber - 1);
            if (line.isBlank()) {
                continue;
            }
            List<String> columns = parseCsvLine(line);
            String type = getColumn(columns, headerIndexes, "type");
            if (!SUPPORTED_TRAIN_TYPES.contains(type)) {
                continue;
            }
            // Por ahora descartamos los mails del dataset que están en español
            String language = getColumn(columns, headerIndexes, "language");
            if (!"en".equals(language)) {
                continue;
            }
            String rawFilename = getColumn(columns, headerIndexes, "raw_filename");
            ExpectedTrainExtractionBuilder builder = builders.computeIfAbsent(rawFilename,
                    ignored -> new ExpectedTrainExtractionBuilder());
            builder.setBookingCode(getColumn(columns, headerIndexes, "booking"));
            builder.setPassenger(getColumn(columns, headerIndexes, "passenger_name"));
            builder.addSegment(
                    getColumn(columns, headerIndexes, "flight_code"),
                    getColumn(columns, headerIndexes, "origin_airport"),
                    getColumn(columns, headerIndexes, "destination_airport"),
                    getColumn(columns, headerIndexes, "date"),
                    getColumn(columns, headerIndexes, "depart_time"),
                    getColumn(columns, headerIndexes, "arrival_time"));
        }
        Assertions.assertFalse(builders.isEmpty(), "No supported train rows found in " + DATASET_CSV_PATH);
        Map<String, ExpectedTrainExtraction> expectedByFile = new LinkedHashMap<>();
        builders.forEach((rawFilename, builder) -> expectedByFile.put(rawFilename, builder.build()));
        return expectedByFile;
    }

    private static Map<String, Integer> parseHeaderIndexes(String headerLine) {
        List<String> headerColumns = parseCsvLine(headerLine);
        Map<String, Integer> indexes = new LinkedHashMap<>();
        for (int index = 0; index < headerColumns.size(); index++) {
            indexes.put(headerColumns.get(index), index);
        }
        List<String> requiredColumns = List.of(
                "type",
                "booking",
                "origin_airport",
                "destination_airport",
                "date",
                "depart_time",
                "arrival_time",
                "passenger_name",
                "flight_code",
                "raw_filename");
        for (String requiredColumn : requiredColumns) {
            Assertions.assertTrue(indexes.containsKey(requiredColumn),
                    "Missing CSV column '%s' in %s".formatted(requiredColumn, DATASET_CSV_PATH));
        }
        return indexes;
    }

    private static String getColumn(List<String> columns, Map<String, Integer> headerIndexes, String columnName) {
        int index = headerIndexes.get(columnName);
        Assertions.assertTrue(index < columns.size(),
                "Missing value for column '%s' in CSV row".formatted(columnName));
        return columns.get(index).trim();
    }

    private static List<String> parseCsvLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                if (inQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (character == ',' && !inQuotes) {
                columns.add(current.toString());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        columns.add(current.toString());
        return columns;
    }

    private record ExpectedTrainExtraction(
            String bookingCode,
            String passenger,
            List<ExpectedSegment> segments
    ) {
    }

    private record ExpectedSegment(
            String trainNumber,
            String originStation,
            String destinationStation,
            String departureDate,
            String departureTime,
            String arrivalTime
    ) {
    }

    private static class ExpectedTrainExtractionBuilder {

        private String bookingCode, passenger;
        private final List<ExpectedSegment> segments = new ArrayList<>();

        private void setBookingCode(String bookingCode) {
            if (isPresent(bookingCode) && this.bookingCode == null) {
                this.bookingCode = bookingCode;
            }
        }

        private void setPassenger(String passenger) {
            if (isPresent(passenger) && this.passenger == null) {
                this.passenger = passenger;
            }
        }

        private void addSegment(String trainNumber, String originStation, String destinationStation, String departureDate, String departureTime, String arrivalTime) {
            if (isPresent(originStation) && isPresent(destinationStation)) {
                segments.add(new ExpectedSegment(
                        emptyToNull(trainNumber),
                        originStation,
                        destinationStation,
                        emptyToNull(departureDate),
                        emptyToNull(departureTime),
                        emptyToNull(arrivalTime)));
            }
        }

        private ExpectedTrainExtraction build() {
            return new ExpectedTrainExtraction(bookingCode, passenger, List.copyOf(segments));
        }

        private static boolean isPresent(String value) {
            return value != null && !value.isBlank();
        }

        private static String emptyToNull(String value) {
            return isPresent(value) ? value : null;
        }

    }
}
