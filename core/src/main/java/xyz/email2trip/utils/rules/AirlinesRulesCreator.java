package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class AirlinesRulesCreator extends AbstractRulesCreator {

    private static final String AIRLINE_NAME_COLUMN = "name";
    private static final String IATA_CODE_COLUMN = "iata_code";
    private static final String ACTIVE_COLUMN = "active";
    private static final String ACTIVE_VALUE = "Y";
    private static final String FLIGHT_NUMBER_TAG = "FLIGHT_NUMBER";
    private static final String OVERWRITE_TYPES = "O,MISC";
    private static final String WEIGHT = "2.0";
    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/airlines.csv").toAbsolutePath().normalize();
    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/airlines.rules").toAbsolutePath().normalize();

    static void main() {
        new AirlinesRulesCreator().generateDefaultRules();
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
        return "airline flight";
    }

    @Override
    protected String outputFileName() {
        return "airlines.rules";
    }

    @Override
    protected boolean hasHeaderRow() {
        return false;
    }

    @Override
    protected Map<String, Integer> resolveColumnIndexes(List<String> firstRowColumns) {
        return fixedColumns(
                "id",
                AIRLINE_NAME_COLUMN,
                "alias",
                IATA_CODE_COLUMN,
                "icao_code",
                "callsign",
                "country",
                ACTIVE_COLUMN
        );
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String iataCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        String active = getColumn(columns, columnIndexes, ACTIVE_COLUMN).trim().toUpperCase();
        return ACTIVE_VALUE.equals(active) && isUsableIataCode(iataCode);
    }

    private boolean isUsableIataCode(String iataCode) {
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

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        String iataCode = getColumn(columns, columnIndexes, IATA_CODE_COLUMN).trim().toUpperCase();
        String pattern = iataCode + "\\d{2,4}";
        return String.join("\t", pattern, FLIGHT_NUMBER_TAG, OVERWRITE_TYPES, WEIGHT);
    }

}
