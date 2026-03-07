package xyz.email2trip.utils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AirportRulesCreator {

    private static final String LARGE_AIRPORT_TYPE = "large_airport";
    private static final String AIRPORT_CODE_TAG = "AIRPORT_CODE";
    private static final String SECONDARY_TAG = "ORGANIZATION";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("src/main/resources/dataset/airports.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("src/main/resources/mail/airports.rules").toAbsolutePath().normalize();

    static void main() {
        try {
            Path inputPath = DEFAULT_INPUT;
            Path outputPath = DEFAULT_OUTPUT;
            List<String> rules = buildRules(inputPath);
            writeRules(outputPath, rules);
            System.out.printf(
                    "Generated %d airport rules from %s into %s%n",
                    rules.size(),
                    inputPath,
                    outputPath
            );
        } catch (Exception exception) {
            System.err.println("Failed to generate flight.rules: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static List<String> buildRules(Path csvPath) throws IOException {
        if (!Files.exists(csvPath)) {
            throw new IllegalArgumentException("CSV dataset not found at " + csvPath);
        }
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new IllegalArgumentException("CSV dataset is empty: " + csvPath);
            }
            Map<String, Integer> headerIndexes = mapHeaders(parseCsvLine(headerLine));
            int typeIndex = requireColumn(headerIndexes, "type");
            int iataIndex = requireColumn(headerIndexes, "iata_code");
            Set<String> airportCodes = new HashSet<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> columns = parseCsvLine(line);
                String type = getColumn(columns, typeIndex);
                String iataCode = getColumn(columns, iataIndex).trim().toUpperCase();
                if (LARGE_AIRPORT_TYPE.equals(type) && !iataCode.isEmpty()) {
                    airportCodes.add(iataCode);
                }
            }
            return airportCodes.stream()
                    .sorted(Comparator.naturalOrder())
                    .map(AirportRulesCreator::toRule)
                    .toList();
        }
    }

    private static Map<String, Integer> mapHeaders(List<String> headers) {
        Map<String, Integer> headerIndexes = new HashMap<>();
        for (int index = 0; index < headers.size(); index++) {
            headerIndexes.put(headers.get(index), index);
        }
        return headerIndexes;
    }

    private static int requireColumn(Map<String, Integer> headerIndexes, String columnName) {
        Integer index = headerIndexes.get(columnName);
        if (index == null) {
            throw new IllegalArgumentException("Missing required CSV column: " + columnName);
        }
        return index;
    }

    private static String getColumn(List<String> columns, int index) {
        return index < columns.size() ? columns.get(index) : "";
    }

    private static List<String> parseCsvLine(String line) {
        List<String> columns = new ArrayList<>();
        StringBuilder currentColumn = new StringBuilder();
        boolean insideQuotes = false;
        for (int index = 0; index < line.length(); index++) {
            char currentChar = line.charAt(index);
            if (currentChar == '"') {
                if (insideQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    currentColumn.append('"');
                    index++;
                } else {
                    insideQuotes = !insideQuotes;
                }
                continue;
            }
            if (currentChar == ',' && !insideQuotes) {
                columns.add(currentColumn.toString());
                currentColumn.setLength(0);
                continue;
            }
            currentColumn.append(currentChar);
        }
        if (insideQuotes) {
            throw new IllegalArgumentException("Malformed CSV row with unclosed quotes");
        }
        columns.add(currentColumn.toString());
        return columns;
    }

    private static String toRule(String airportCode) {
        return String.join("\t", airportCode, AIRPORT_CODE_TAG, SECONDARY_TAG, WEIGHT);
    }

    private static void writeRules(Path outputPath, List<String> rules) throws IOException {
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            for (String rule : rules) {
                writer.write(rule);
                writer.newLine();
            }
        }
    }

}
