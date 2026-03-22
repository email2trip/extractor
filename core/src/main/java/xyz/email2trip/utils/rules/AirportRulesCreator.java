package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class AirportRulesCreator extends AbstractRulesCreator {

    private static final String LARGE_AIRPORT_TYPE = "large_airport";
    private static final String MEDIUM_AIRPORT_TYPE = "medium_airport";
    private static final String TYPE_COLUMN = "type";
    private static final String IATA_CODE_COLUMN = "iata_code";
    private static final String MUNICIPALITY_COLUMN = "municipality";
    private static final String AIRPORT_CODE_TAG = "AIRPORT_CODE";
    private static final String OVERWRITE_TYPES = "O,MISC,ORGANIZATION";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/airports.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/airports.rules").toAbsolutePath().normalize();

    static void main() {
        new AirportRulesCreator().generateDefaultRules();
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
        return "airport";
    }

    @Override
    protected String outputFileName() {
        return "airports.rules";
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String type = getColumn(columns, columnIndexes, TYPE_COLUMN);
        String iataCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        return (LARGE_AIRPORT_TYPE.equals(type) || MEDIUM_AIRPORT_TYPE.equals(type)) && !iataCode.isEmpty();
    }

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        String airportCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        return String.join("\t", airportCode, AIRPORT_CODE_TAG, OVERWRITE_TYPES, WEIGHT);
    }

    @Override
    protected List<String> mapRuleValues(List<String> columns, Map<String, Integer> columnIndexes) {
        String airportCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        String municipality = sanitizeMunicipality(getColumn(columns, columnIndexes, MUNICIPALITY_COLUMN));
        List<String> ruleValues = new java.util.ArrayList<>();
        ruleValues.add(String.join("\t", airportCode, AIRPORT_CODE_TAG, OVERWRITE_TYPES, WEIGHT));
        if (!municipality.isBlank()) {
            String airportAndMunicipality = escapeRegexTokens(airportCode + " " + municipality);
            ruleValues.add(String.join("\t", airportAndMunicipality, AIRPORT_CODE_TAG, OVERWRITE_TYPES, WEIGHT));
        }
        return ruleValues;
    }

    private String sanitizeMunicipality(String municipality) {
        String normalizedMunicipality = normalizeTextValue(municipality);
        return normalizedMunicipality.replaceAll("\\s*\\([^)]*\\)", "").trim();
    }

}
