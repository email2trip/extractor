package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static xyz.email2trip.common.train.TrainStationNameUtils.aliasVariants;
import static xyz.email2trip.common.train.TrainStationNameUtils.sanitizeStationName;

public class EUTrainStationAliasRulesCreator extends AbstractRulesCreator {

    private static final String NAME_COLUMN = "name";

    private static final List<String> ALIAS_COLUMNS = List.of("info:en");

    private static final String STATION_NAME_TAG = "TRAIN_STATION";

    private static final String OVERWRITE_TYPES = String.join(",",
            "O",
            "PERSON",
            "MISC",
            "ORGANIZATION",
            "LOCATION",
            "CITY",
            "STATE_OR_PROVINCE",
            "COUNTRY"
    );

    private static final String WEIGHT = "3.0";

    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/trains/eu/stations.csv")
                    .toAbsolutePath()
                    .normalize();

    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/eu-train-stations-aliases.rules")
                    .toAbsolutePath()
                    .normalize();

    @Override
    protected char csvSeparator() {
        return ';';
    }

    static void main() {
        new EUTrainStationAliasRulesCreator().generateDefaultRules();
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
        return "European train station aliases";
    }

    @Override
    protected String outputFileName() {
        return "eu-train-stations-aliases.rules";
    }

    @Override
    protected boolean includeRow(List<String> columns, Map<String, Integer> columnIndexes) {
        String baseStationName = sanitizeStationName(getColumn(columns, columnIndexes, NAME_COLUMN));
        return !baseStationName.isBlank();
    }

    @Override
    protected String mapRuleValue(List<String> columns, Map<String, Integer> columnIndexes) {
        String baseStationName = sanitizeStationName(getColumn(columns, columnIndexes, NAME_COLUMN));
        return String.join("\t",
                escapeRegexTokens(baseStationName),
                STATION_NAME_TAG,
                OVERWRITE_TYPES,
                WEIGHT);
    }

    @Override
    protected List<String> mapRuleValues(List<String> columns, Map<String, Integer> columnIndexes) {
        String rawBaseStationName = getColumn(columns, columnIndexes, NAME_COLUMN);
        String baseStationName = sanitizeStationName(getColumn(columns, columnIndexes, NAME_COLUMN));
        Set<String> aliases = new LinkedHashSet<>();
        if (shouldIncludeBaseStationName(rawBaseStationName, baseStationName)) {
            aliases.add(baseStationName);
        }
        for (String aliasColumn : ALIAS_COLUMNS) {
            if (columnIndexes.containsKey(aliasColumn)) {
                String alias = sanitizeStationName(getColumn(columns, columnIndexes, aliasColumn));
                if (!alias.isBlank()) {
                    aliases.add(alias);
                }
            }
        }
        Set<String> ruleValues = new LinkedHashSet<>();
        for (String alias : aliases) {
            for (String variant : aliasVariants(baseStationName, alias)) {
                String sanitizedVariant = sanitizeStationName(variant);
                if (!sanitizedVariant.isBlank()) {
                    ruleValues.add(String.join("\t",
                            escapeRegexTokens(sanitizedVariant),
                            STATION_NAME_TAG,
                            OVERWRITE_TYPES,
                            WEIGHT));
                }
            }
        }
        return new ArrayList<>(ruleValues);
    }

    private boolean shouldIncludeBaseStationName(String rawBaseStationName, String baseStationName) {
        if (rawBaseStationName == null || rawBaseStationName.isBlank()) {
            return false;
        }
        /*
         * Solo conservar nombres base con guion, porque sirven para:
         * Budapest-Kelenföld -> Budapest Kelenföld -> Budapest, Kelenföld
         */
        return rawBaseStationName.contains("-");
    }

}
