package xyz.email2trip.utils.rules;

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

public abstract class AbstractRulesCreator {

    protected void generateDefaultRules() {
        try {
            Path inputPath = defaultInputPath();
            Path outputPath = defaultOutputPath();
            List<String> rules = buildRules(inputPath);
            writeRules(outputPath, rules);
            System.out.println(
                    "Generated %d %s rules from %s into %s".formatted(
                            rules.size(),
                            rulesDescription(),
                            inputPath,
                            outputPath
                    ));
        } catch (Exception ex) {
            System.err.printf("Failed to generate %s: %s%n", outputFileName(), ex.getMessage());
            System.exit(1);
        }
    }

    protected abstract Path defaultInputPath();

    protected abstract Path defaultOutputPath();

    protected abstract String rulesDescription();

    protected abstract String outputFileName();

    protected boolean hasHeaderRow() {
        return true;
    }

    protected Map<String, Integer> resolveColumnIndexes(List<String> firstRowColumns) {
        return mapHeaders(firstRowColumns);
    }

    protected abstract boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes);

    protected abstract String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes);

    protected List<String> mapRuleValues(List<String> columns, Map<String, Integer> columnIndexes) {
        return List.of(mapRuleValue(columns, columnIndexes));
    }

    private List<String> buildRules(Path csvPath) throws IOException {
        if (!Files.exists(csvPath)) {
            throw new IllegalArgumentException("CSV dataset not found at " + csvPath);
        }
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String firstLine = reader.readLine();
            if (firstLine == null || firstLine.isBlank()) {
                throw new IllegalArgumentException("CSV dataset is empty: " + csvPath);
            }
            List<String> firstRowColumns = parseCsvLine(firstLine);
            Map<String, Integer> columnIndexes = resolveColumnIndexes(firstRowColumns);
            Set<String> rules = new HashSet<>();
            if (!hasHeaderRow() && includeRow(firstRowColumns, columnIndexes)) {
                rules.addAll(mapRuleValues(firstRowColumns, columnIndexes));
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                List<String> columns = parseCsvLine(line);
                if (includeRow(columns, columnIndexes)) {
                    rules.addAll(mapRuleValues(columns, columnIndexes));
                }
            }
            return rules.stream()
                    .sorted(Comparator.naturalOrder())
                    .toList();
        }
    }

    protected static Map<String, Integer> mapHeaders(List<String> headers) {
        Map<String, Integer> headerIndexes = new HashMap<>();
        for (int index = 0; index < headers.size(); index++) {
            headerIndexes.put(headers.get(index), index);
        }
        return headerIndexes;
    }

    protected static Map<String, Integer> fixedColumns(String... columnNames) {
        Map<String, Integer> columnIndexes = new HashMap<>();
        for (int index = 0; index < columnNames.length; index++) {
            columnIndexes.put(columnNames[index], index);
        }
        return columnIndexes;
    }

    protected static int requireColumn(Map<String, Integer> columnIndexes, String columnName) {
        Integer index = columnIndexes.get(columnName);
        if (index == null) {
            throw new IllegalArgumentException("Missing required CSV column: " + columnName);
        }
        return index;
    }

    protected static String getColumn(List<String> columns, Map<String, Integer> columnIndexes, String columnName) {
        return getColumn(columns, requireColumn(columnIndexes, columnName));
    }

    protected static String getColumn(List<String> columns, int index) {
        return index < columns.size() ? columns.get(index) : "";
    }

    protected static boolean isMissingValue(String value) {
        String trimmedValue = value == null ? "" : value.trim();
        return trimmedValue.isEmpty() || "\\N".equals(trimmedValue);
    }

    protected static String normalizeTextValue(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    protected static String escapeRegexTokens(String value) {
        String normalizedValue = normalizeTextValue(value);
        if (normalizedValue.isEmpty()) {
            return normalizedValue;
        }
        String[] tokens = normalizedValue.split(" ");
        List<String> escapedTokens = new ArrayList<>(tokens.length);
        for (String token : tokens) {
            escapedTokens.add(escapeRegexToken(token));
        }
        return String.join(" ", escapedTokens);
    }

    private static String escapeRegexToken(String token) {
        StringBuilder escapedToken = new StringBuilder(token.length());
        for (int index = 0; index < token.length(); index++) {
            char currentChar = token.charAt(index);
            if ("\\.^$|?*+()[]{}".indexOf(currentChar) >= 0) {
                escapedToken.append('\\');
            }
            escapedToken.append(currentChar);
        }
        return escapedToken.toString();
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
