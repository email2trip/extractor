package xyz.email2trip.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AirlinesRulesCreator {

    private static final int IATA_CODE_INDEX = 3;
    private static final int ACTIVE_INDEX = 7;
    private static final String ACTIVE_VALUE = "Y";
    private static final String FLIGHT_NUMBER_TAG = "FLIGHT_NUMBER";
    private static final String OVERWRITE_TYPES = "O,MISC";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("src/main/resources/dataset/airlines.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("src/main/resources/mail/airlines.rules").toAbsolutePath().normalize();

    static void main() {
        try {
            Path inputPath = DEFAULT_INPUT;
            Path outputPath = DEFAULT_OUTPUT;
            List<String> rules = buildRules(inputPath);
            AirportRulesCreator.writeRules(outputPath, rules);
            System.out.printf(
                    "Generated %d airline flight rules from %s into %s%n",
                    rules.size(),
                    inputPath,
                    outputPath
            );
        } catch (Exception exception) {
            System.err.println("Failed to generate airlines.rules: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static List<String> buildRules(Path csvPath) throws IOException {
        if (!Files.exists(csvPath)) {
            throw new IllegalArgumentException("CSV dataset not found at " + csvPath);
        }
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            Set<String> airlineCodes = new HashSet<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> columns = AirportRulesCreator.parseCsvLine(line);
                String iataCode = AirportRulesCreator.getColumn(columns, IATA_CODE_INDEX).trim().toUpperCase();
                String active = AirportRulesCreator.getColumn(columns, ACTIVE_INDEX).trim().toUpperCase();
                if (ACTIVE_VALUE.equals(active) && isUsableIataCode(iataCode)) {
                    airlineCodes.add(iataCode);
                }
            }
            return airlineCodes.stream()
                    .sorted(Comparator.naturalOrder())
                    .map(AirlinesRulesCreator::toRule)
                    .toList();
        }
    }

    private static boolean isUsableIataCode(String iataCode) {
        if (iataCode.length() != 2) {
            return false;
        }
        for (int index = 0; index < iataCode.length(); index++) {
            char currentChar = iataCode.charAt(index);
            if (!Character.isLetterOrDigit(currentChar) || currentChar > 127) {
                return false;
            }
        }
        return true;
    }

    private static String toRule(String iataCode) {
        String pattern = iataCode + "\\d{3,4}";
        return String.join("\t", pattern, FLIGHT_NUMBER_TAG, OVERWRITE_TYPES, WEIGHT);
    }

}
