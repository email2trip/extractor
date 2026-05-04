package xyz.email2trip.utils.rules;

import java.util.List;
import java.util.Map;

public abstract class TrainStationRulesCreator extends AbstractRulesCreator {

    private static final String DEFAULT_STOP_NAME_COLUMN = "stop_name";

    private static final String STATION_NAME_TAG = "TRAIN_STATION";

    // "VANCOUVER" era tomado como PERSON.
    private static final String OVERWRITE_TYPES =
            "O,PERSON,MISC,ORGANIZATION,LOCATION,CITY,STATE_OR_PROVINCE,COUNTRY";

    private static final String WEIGHT = "2.0";

    @Override
    protected String rulesDescription() {
        return "train station";
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String stopCode = getColumn(columns, columnIndexes, stopCodeColumn()).trim();
        String stopName = getColumn(columns, columnIndexes, stopNameColumn()).trim();
        return !stopCode.isBlank() && !stopName.isBlank();
    }

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        String stopName = sanitizeStationName(getColumn(columns, columnIndexes, stopNameColumn()));
        return String.join("\t", stopName, STATION_NAME_TAG, OVERWRITE_TYPES, WEIGHT);
    }

    protected String stopNameColumn() {
        return DEFAULT_STOP_NAME_COLUMN;
    }

    protected abstract String stopCodeColumn();

    protected String sanitizeStationName(String stationName) {
        String normalizedStationName = normalizeTextValue(stationName);
        return normalizedStationName
                .replaceAll("\\s*\\([^)]*\\)", "")
                .trim();
    }

}