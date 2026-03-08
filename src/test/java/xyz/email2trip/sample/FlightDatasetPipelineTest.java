package xyz.email2trip.sample;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;
import xyz.email2trip.model.CustomEntityType;
import xyz.email2trip.pipeline.FlightPipeline;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class FlightDatasetPipelineTest {

    private static final Path RAW_EMAIL_DIRECTORY = Path.of("../dataset/data/raw");
    private static final Path DATASET_CSV_PATH = Path.of("../dataset/data/structured/dataset.csv");

    @TestFactory
    Stream<DynamicTest> extractExpectedFlightEntitiesFromAllDatasetEmails() throws IOException {
        Map<String, ExpectedFlightExtraction> expectedByFile = loadExpectedExtractions();
        return expectedByFile.entrySet().stream()
                .map(entry -> DynamicTest.dynamicTest(entry.getKey(),
                        () -> assertEmailMatchesDataset(entry.getKey(), entry.getValue())));
    }

    private static void assertEmailMatchesDataset(String rawFilename, ExpectedFlightExtraction expected) {
        CoreDocument doc = FlightPipeline.annotateText(extractVisibleText(RAW_EMAIL_DIRECTORY.resolve(rawFilename)));
        ActualFlightExtraction actual = ActualFlightExtraction.from(doc);
        Assertions.assertAll(rawFilename,
                () -> assertSetEquals(CustomEntityType.AIRPORT_CODE.toString(), expected.airportCodes(), actual.airportCodes()),
                () -> assertSetEquals(CustomEntityType.FLIGHT_NUMBER.toString(), expected.flightNumbers(), actual.flightNumbers()),
                () -> assertSetEquals(CustomEntityType.PNR_CODE.toString(), expected.pnrCodes(), actual.pnrCodes())
        );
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

    private static String extractVisibleText(Path emlPath) {
        Email email = EmailConverter.emlToEmail(emlPath.toFile());
        String htmlText = email.getHTMLText();
        if (htmlText != null && !htmlText.isBlank()) {
            return Jsoup.parse(htmlText).text();
        }
        String plainText = email.getPlainText();
        return plainText == null ? "" : plainText;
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
            if (!"flight".equals(type)) {
                continue;
            }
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
            builder.addPnrCode(getColumn(columns, headerIndexes, "booking"));
        }
        Assertions.assertFalse(builders.isEmpty(), "No flight rows found in " + DATASET_CSV_PATH);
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
            Set<String> airportCodes,
            Set<String> flightNumbers,
            Set<String> pnrCodes
    ) {
    }

    private static final class ExpectedFlightExtractionBuilder {

        private final Set<String> airportCodes = new LinkedHashSet<>();
        private final Set<String> flightNumbers = new LinkedHashSet<>();
        private final Set<String> pnrCodes = new LinkedHashSet<>();

        private void addAirportCode(String airportCode) {
            addIfPresent(airportCodes, airportCode);
        }

        private void addFlightNumber(String flightNumber) {
            addIfPresent(flightNumbers, flightNumber);
        }

        private void addPnrCode(String pnrCode) {
            addIfPresent(pnrCodes, pnrCode);
        }

        private ExpectedFlightExtraction build() {
            return new ExpectedFlightExtraction(
                    Set.copyOf(airportCodes),
                    Set.copyOf(flightNumbers),
                    Set.copyOf(pnrCodes));
        }

        private static void addIfPresent(Set<String> values, String value) {
            if (value != null && !value.isBlank()) {
                values.add(value);
            }
        }
    }

    private record ActualFlightExtraction(
            Set<String> airportCodes,
            Set<String> flightNumbers,
            Set<String> pnrCodes
    ) {

        private static ActualFlightExtraction from(CoreDocument doc) {
            Set<String> airportCodes = new LinkedHashSet<>();
            Set<String> flightNumbers = new LinkedHashSet<>();
            Set<String> pnrCodes = new LinkedHashSet<>();
            CoreEntityMention primaryPerson = null;

            for (CoreEntityMention entityMention : doc.entityMentions()) {
                String entityType = entityMention.entityType();
                if (CustomEntityType.AIRPORT_CODE.toString().equals(entityType)) {
                    airportCodes.add(entityMention.text());
                } else if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityType)) {
                    flightNumbers.add(entityMention.text());
                } else if (CustomEntityType.PNR_CODE.toString().equals(entityType)) {
                    pnrCodes.add(entityMention.text());
                }
            }

            return new ActualFlightExtraction(
                    Set.copyOf(airportCodes),
                    Set.copyOf(flightNumbers),
                    Set.copyOf(pnrCodes));
        }

    }

}
