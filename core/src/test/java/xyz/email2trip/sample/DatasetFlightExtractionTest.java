package xyz.email2trip.sample;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.Assumptions;
import xyz.email2trip.model.CustomEntityType;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.pipeline.FlightExtractionService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class DatasetFlightExtractionTest {

    private static final Path RAW_EMAIL_DIRECTORY = Path.of("../../dataset/data/raw");
    private static final Path DATASET_CSV_PATH = Path.of("../../dataset/data/structured/dataset.csv");
    private static final Set<String> SUPPORTED_FLIGHT_TYPES = Set.of(
            "flight_confirmation", "flight_checkin_reminder", "flight_boarding_pass");
    private static final String SINGLE_EMAIL_PROPERTY = "dataset.rawFilename";

    // Permite depurar un caso puntual sin correr toda la suite del dataset.
    @Test
    public void extractExpectedFlightEntitiesFromSelectedDatasetEmail() throws IOException {
        String rawFilename = System.getProperty(SINGLE_EMAIL_PROPERTY);
        Assumptions.assumeTrue(rawFilename != null && !rawFilename.isBlank(),
                "Set -D%s=flight_042.eml to run a single dataset email.".formatted(SINGLE_EMAIL_PROPERTY));
        Map<String, ExpectedFlightExtraction> expectedByFile = loadExpectedExtractions();
        ExpectedFlightExtraction expected = expectedByFile.get(rawFilename);
        Assertions.assertNotNull(expected,
                "No supported English dataset row found for raw_filename='%s'.".formatted(rawFilename));
        assertEmailMatchesDataset(rawFilename, expected);
    }

    @TestFactory
    public Stream<DynamicTest> extractExpectedFlightEntitiesFromAllDatasetEmails() throws IOException {
        Map<String, ExpectedFlightExtraction> expectedByFile = loadExpectedExtractions();
        return expectedByFile.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> DynamicTest.dynamicTest(entry.getKey(),
                        () -> assertEmailMatchesDataset(entry.getKey(), entry.getValue())));
    }

    private static void assertEmailMatchesDataset(String rawFilename, ExpectedFlightExtraction expected) {
        FlightExtractionResult actual = FlightExtractionService.extractFromEml(RAW_EMAIL_DIRECTORY.resolve(rawFilename)).extraction();
        Assertions.assertAll(rawFilename,
                () -> Assertions.assertEquals(expected.passenger(), actual.passenger()),
                () -> Assertions.assertEquals(expected.pnr(), actual.pnr()),
                () -> assertSegmentsEquals(expected.segments(), actual.segments()),
                () -> assertSetEquals(CustomEntityType.AIRPORT_CODE.toString(), expected.airportCodes(), Set.copyOf(actual.raw().airportCodes())),
                () -> assertSetEquals(CustomEntityType.FLIGHT_NUMBER.toString(), expected.flightNumbers(), Set.copyOf(actual.raw().flightNumbers())));
    }

    private static void assertSetEquals(String fieldName, Set<String> expected, Set<String> actual) {
        Set<String> missing = new TreeSet<>(expected);
        missing.removeAll(actual);
        Set<String> extra = new TreeSet<>(actual);
        extra.removeAll(expected);
        Assertions.assertTrue(missing.isEmpty() && extra.isEmpty(),
                """
                %s mismatch.
                Expected: %s
                Actual: %s
                Missing: %s
                Extra: %s
                """.formatted(fieldName, expected, actual, missing, extra));
    }

    private static void assertSegmentsEquals(List<ExpectedSegment> expected, List<FlightExtractionResult.FlightSegment> actual) {
        List<ExpectedSegment> normalizedActual = actual.stream()
                .map(segment -> new ExpectedSegment(
                        segment.flightNumber(),
                        segment.departureAirport(),
                        segment.arrivalAirport(),
                        segment.departureDate(),
                        segment.departureTime()))
                .toList();
        Assertions.assertEquals(expected, normalizedActual);
    }

    private static Map<String, ExpectedFlightExtraction> loadExpectedExtractions() throws IOException {
        List<String> lines = Files.readAllLines(DATASET_CSV_PATH);
        Assertions.assertFalse(lines.isEmpty(), "Structured dataset CSV is empty: " + DATASET_CSV_PATH);
        Map<String, Integer> headerIndexes = parseHeaderIndexes(lines.getFirst());
        Map<String, ExpectedFlightExtractionBuilder> builders = new LinkedHashMap<>();
        for (int lineNumber = 2; lineNumber <= lines.size(); lineNumber++) {
            String line = lines.get(lineNumber - 1);
            if (line.isBlank()) {
                continue;
            }
            String[] columns = line.split(",", -1);
            String type = getColumn(columns, headerIndexes, "type");
            if (!SUPPORTED_FLIGHT_TYPES.contains(type)) {
                continue;
            }
            // Por ahora descartamos los mails del dataset que están en español
            String language = getColumn(columns, headerIndexes, "language");
            if (!"en".equals(language)) {
                continue;
            }
            String rawFilename = getColumn(columns, headerIndexes, "raw_filename");
            ExpectedFlightExtractionBuilder builder = builders.computeIfAbsent(rawFilename,
                    ignored -> new ExpectedFlightExtractionBuilder());
            builder.addAirportCode(getColumn(columns, headerIndexes, "origin_airport"));
            builder.addAirportCode(getColumn(columns, headerIndexes, "destination_airport"));
            builder.addFlightNumber(getColumn(columns, headerIndexes, "flight_code"));
            builder.setPnr(getColumn(columns, headerIndexes, "booking"));
            builder.setPassenger(getColumn(columns, headerIndexes, "passenger_name"));
            builder.addSegment(
                    getColumn(columns, headerIndexes, "flight_code"),
                    getColumn(columns, headerIndexes, "origin_airport"),
                    getColumn(columns, headerIndexes, "destination_airport"),
                    getColumn(columns, headerIndexes, "date"),
                    getColumn(columns, headerIndexes, "depart_time"));
        }
        Assertions.assertFalse(builders.isEmpty(), "No supported flight rows found in " + DATASET_CSV_PATH);
        Map<String, ExpectedFlightExtraction> expectedByFile = new LinkedHashMap<>();
        builders.forEach((rawFilename, builder) -> expectedByFile.put(rawFilename, builder.build()));
        return expectedByFile;
    }

    private static Map<String, Integer> parseHeaderIndexes(String headerLine) {
        String[] headerColumns = headerLine.split(",", -1);
        Map<String, Integer> indexes = new LinkedHashMap<>();
        for (int index = 0; index < headerColumns.length; index++) {
            indexes.put(headerColumns[index], index);
        }
        List<String> requiredColumns = List.of(
                "type",
                "booking",
                "origin_airport",
                "destination_airport",
                "date",
                "depart_time",
                "passenger_name",
                "flight_code",
                "raw_filename",
                "language");
        for (String requiredColumn : requiredColumns) {
            Assertions.assertTrue(indexes.containsKey(requiredColumn),
                    "Missing CSV column '%s' in %s".formatted(requiredColumn, DATASET_CSV_PATH));
        }
        return indexes;
    }

    private static String getColumn(String[] columns, Map<String, Integer> headerIndexes, String columnName) {
        int index = headerIndexes.get(columnName);
        Assertions.assertTrue(index < columns.length,
                "Missing value for column '%s' in CSV row".formatted(columnName));
        return columns[index].trim();
    }

    private record ExpectedFlightExtraction(
            String pnr,
            String passenger,
            Set<String> airportCodes,
            Set<String> flightNumbers,
            List<ExpectedSegment> segments
    ) {
    }

    private record ExpectedSegment(
            String flightNumber,
            String departureAirport,
            String arrivalAirport,
            String departureDate,
            String departureTime
    ) {
    }

    private static class ExpectedFlightExtractionBuilder {

        private String pnr, passenger;
        private final Set<String> airportCodes = new LinkedHashSet<>();
        private final Set<String> flightNumbers = new LinkedHashSet<>();
        private final List<ExpectedSegment> segments = new ArrayList<>();

        private void setPnr(String pnr) {
            if (!isPresent(pnr)) {
                return;
            }
            if (this.pnr == null) {
                this.pnr = pnr;
                return;
            }
            Assertions.assertEquals(this.pnr, pnr);
        }

        private void setPassenger(String passenger) {
            if (!isPresent(passenger)) {
                return;
            }
            if (this.passenger == null) {
                this.passenger = passenger;
                return;
            }
            Assertions.assertEquals(this.passenger, passenger);
        }

        private void addAirportCode(String airportCode) {
            addIfPresent(airportCodes, airportCode);
        }

        private void addFlightNumber(String flightNumber) {
            addIfPresent(flightNumbers, flightNumber);
        }

        private void addSegment(String flightNumber, String departureAirport, String arrivalAirport, String departureDate, String departureTime) {
            if (isPresent(flightNumber) && isPresent(departureAirport) && isPresent(arrivalAirport)) {
                segments.add(new ExpectedSegment(flightNumber, departureAirport, arrivalAirport, departureDate, departureTime));
            }
        }

        private ExpectedFlightExtraction build() {
            return new ExpectedFlightExtraction(
                    pnr,
                    passenger,
                    Set.copyOf(airportCodes),
                    Set.copyOf(flightNumbers),
                    List.copyOf(segments));
        }

        private static void addIfPresent(Set<String> values, String value) {
            if (value != null && !value.isBlank()) {
                values.add(value);
            }
        }

        private static boolean isPresent(String value) {
            return value != null && !value.isBlank();
        }

    }

}
