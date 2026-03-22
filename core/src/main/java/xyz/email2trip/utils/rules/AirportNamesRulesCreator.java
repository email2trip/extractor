package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class AirportNamesRulesCreator extends AbstractRulesCreator {

    private static final String NAME_COLUMN = "name";
    private static final String IATA_CODE_COLUMN = "iata_code";
    private static final String AIRPORT_NAME_TAG = "AIRPORT_NAME";
    private static final String OVERWRITE_TYPES = "O,MISC,ORGANIZATION,PERSON";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/airports.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/airport-names.rules").toAbsolutePath().normalize();

    static void main() {
        new AirportNamesRulesCreator().generateDefaultRules();
    }

    @Override
    protected Path defaultInputPath() {
        return DEFAULT_INPUT;
    }

    @Override
    protected Path defaultOutputPath() {
        return DEFAULT_OUTPUT;
    }

    @Override
    protected String rulesDescription() {
        return "airport name";
    }

    @Override
    protected String outputFileName() {
        return "airport-names.rules";
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String airportName = normalizeTextValue(getColumn(columns, columnIndexes, NAME_COLUMN));
        String iataCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        return !airportName.isEmpty() && !iataCode.isEmpty();
    }

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        String airportName = escapeRegexTokens(getColumn(columns, columnIndexes, NAME_COLUMN));
        return String.join("\t", airportName, AIRPORT_NAME_TAG, OVERWRITE_TYPES, WEIGHT);
    }

    @Override
    protected List<String> mapRuleValues(List<String> columns, Map<String, Integer> columnIndexes) {
        String airportName = normalizeTextValue(getColumn(columns, columnIndexes, NAME_COLUMN));
        LinkedHashSet<String> rules = new LinkedHashSet<>();
        addRule(rules, airportName);
        addRule(rules, removeSuffix(airportName, " Airport"));
        addRule(rules, removeSuffix(airportName, " International Airport"));
        return new ArrayList<>(rules);
    }

    private void addRule(LinkedHashSet<String> rules, String airportName) {
        if (airportName == null || airportName.isBlank()) {
            return;
        }
        rules.add(String.join("\t", escapeRegexTokens(airportName), AIRPORT_NAME_TAG, OVERWRITE_TYPES, WEIGHT));
    }

    private String removeSuffix(String value, String suffix) {
        return value.endsWith(suffix) ? value.substring(0, value.length() - suffix.length()).trim() : null;
    }

}
