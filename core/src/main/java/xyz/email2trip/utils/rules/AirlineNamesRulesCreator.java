package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class AirlineNamesRulesCreator extends AbstractRulesCreator {

    private static final String NAME_COLUMN = "name";
    private static final String CALLSIGN_COLUMN = "callsign";
    private static final String ACTIVE_COLUMN = "active";
    private static final String ACTIVE_VALUE = "Y";
    private static final String AIRLINE_NAME_TAG = "AIRLINE_NAME";
    private static final String OVERWRITE_TYPES = "O,MISC,ORGANIZATION";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/airlines.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/airline-names.rules").toAbsolutePath().normalize();

    static void main() {
        new AirlineNamesRulesCreator().generateDefaultRules();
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
        return "airline name";
    }

    @Override
    protected String outputFileName() {
        return "airline-names.rules";
    }

    @Override
    protected boolean hasHeaderRow() {
        return false;
    }

    @Override
    protected Map<String, Integer> resolveColumnIndexes(List<String> firstRowColumns) {
        return fixedColumns(
                "id",
                NAME_COLUMN,
                "alias",
                "iata_code",
                "icao_code",
                CALLSIGN_COLUMN,
                "country",
                ACTIVE_COLUMN
        );
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String active = getColumn(columns, columnIndexes, ACTIVE_COLUMN).trim().toUpperCase();
        return ACTIVE_VALUE.equals(active) && hasAnyUsableName(columns, columnIndexes);
    }

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        throw new UnsupportedOperationException("AirlineNamesRulesCreator uses multiple rule values per row");
    }

    @Override
    protected List<String> mapRuleValues(List<String> columns, Map<String, Integer> columnIndexes) {
        LinkedHashSet<String> rules = new LinkedHashSet<>();
        addRuleIfPresent(rules, getColumn(columns, columnIndexes, NAME_COLUMN));
        addRuleIfPresent(rules, getColumn(columns, columnIndexes, CALLSIGN_COLUMN));
        return new ArrayList<>(rules);
    }

    private boolean hasAnyUsableName(List<String> columns, Map<String, Integer> columnIndexes) {
        return !isMissingValue(getColumn(columns, columnIndexes, NAME_COLUMN))
                || !isMissingValue(getColumn(columns, columnIndexes, CALLSIGN_COLUMN));
    }

    private void addRuleIfPresent(LinkedHashSet<String> rules, String rawValue) {
        if (isMissingValue(rawValue)) {
            return;
        }
        String normalizedValue = escapeRegexTokens(rawValue);
        if (!normalizedValue.isEmpty()) {
            rules.add(String.join("\t", normalizedValue, AIRLINE_NAME_TAG, OVERWRITE_TYPES, WEIGHT));
        }
    }

}
