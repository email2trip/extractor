package xyz.email2trip.utils.rules;

import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
            for (String variant : stationAliasVariants(baseStationName, alias)) {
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

    private Set<String> stationAliasVariants(String baseStationName, String alias) {
        Set<String> variants = new LinkedHashSet<>();
        String cleanBase = sanitizeStationName(baseStationName);
        String cleanAlias = sanitizeStationName(alias);
        if (cleanAlias.isBlank()) {
            return variants;
        }
        variants.add(cleanAlias);

        /*
         * München Hbf -> Munchen Hbf
         */
        String aliasWithoutAccents = removeAccents(cleanAlias);
        if (!aliasWithoutAccents.equals(cleanAlias)) {
            variants.add(aliasWithoutAccents);
        }

        /*
         * Hbf = Hauptbahnhof.
         *
         * Wien Hbf + Vienna ->
         * - Vienna Hbf
         * - Vienna, Hbf
         * - Vienna Hauptbahnhof
         * - Vienna Central Station
         * - Vienna Main Station
         */
        if (endsWithToken(cleanBase, "Hbf") && !cleanAlias.equals(cleanBase)) {
            addSuffixVariants(variants, cleanAlias, "Hbf");
            variants.add(cleanAlias + " Hauptbahnhof");
            variants.add(cleanAlias + " Central Station");
            variants.add(cleanAlias + " Main Station");
            if (!aliasWithoutAccents.equals(cleanAlias)) {
                addSuffixVariants(variants, aliasWithoutAccents, "Hbf");
                variants.add(aliasWithoutAccents + " Hauptbahnhof");
                variants.add(aliasWithoutAccents + " Central Station");
                variants.add(aliasWithoutAccents + " Main Station");
            }
        }

        /*
         * hl.n. / hl. n. = hlavní nádraží.
         *
         * Praha hl.n. + Prague ->
         * - Prague hl.n.
         * - Prague, hl.n.
         * - Prague Main Station
         * - Prague Central Station
         * - Prague, MS
         */
        if (containsMainStationAbbreviation(cleanBase) && !cleanAlias.equals(cleanBase)) {
            addSuffixVariants(variants, cleanAlias, "hl.n.");
            addSuffixVariants(variants, aliasWithoutAccents, "hl.n.");
            variants.add(cleanAlias + " Main Station");
            variants.add(cleanAlias + " Central Station");
            variants.add(cleanAlias + ", MS");
            if (!aliasWithoutAccents.equals(cleanAlias)) {
                variants.add(aliasWithoutAccents + " Main Station");
                variants.add(aliasWithoutAccents + " Central Station");
                variants.add(aliasWithoutAccents + ", MS");
            }
        }

        /*
         * Wien Hbf + Vienna -> Vienna Hbf
         * Budapest Kelenföld + Budapest -> Budapest Kelenföld
         */
        String baseSuffix = suffixAfterFirstToken(cleanBase);
        if (!baseSuffix.isBlank()
                && !cleanAlias.equals(cleanBase)
                && isSingleToken(cleanAlias)
                && !aliasAlreadyEndsWithSuffix(cleanAlias, baseSuffix)) {
            variants.add(cleanAlias + " " + baseSuffix);
            variants.add(cleanAlias + ", " + baseSuffix);
            String suffixWithoutAccents = removeAccents(baseSuffix);
            if (!suffixWithoutAccents.equals(baseSuffix)) {
                variants.add(cleanAlias + " " + suffixWithoutAccents);
                variants.add(cleanAlias + ", " + suffixWithoutAccents);
            }
            if (!aliasWithoutAccents.equals(cleanAlias)) {
                variants.add(aliasWithoutAccents + " " + baseSuffix);
                variants.add(aliasWithoutAccents + ", " + baseSuffix);
                if (!suffixWithoutAccents.equals(baseSuffix)) {
                    variants.add(aliasWithoutAccents + " " + suffixWithoutAccents);
                    variants.add(aliasWithoutAccents + ", " + suffixWithoutAccents);
                }
            }
        }

        /*
         * Variante con coma para nombres de dos partes:
         * Budapest Kelenföld -> Budapest, Kelenföld
         */
        String commaVariant = commaAfterFirstToken(cleanBase);
        if (!commaVariant.equals(cleanBase)) {
            variants.add(commaVariant);
        }
        return variants;
    }

    private void addSuffixVariants(Set<String> variants, String alias, String suffix) {
        if (alias == null || alias.isBlank()) {
            return;
        }
        variants.add(alias + " " + suffix);
        variants.add(alias + ", " + suffix);
    }

    private String sanitizeStationName(String stationName) {
        String normalizedStationName = normalizeTextValue(stationName);
        return normalizedStationName
                .replaceAll("\\s*\\([^)]*\\)", "")
                // para convertir guiones en espacios por ej para Budapest-Kelenföld
                .replaceAll("(?<=\\p{L})-(?=\\p{L})", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean endsWithToken(String value, String token) {
        return value.toLowerCase(Locale.ROOT)
                .matches(".*(?:^|\\s)" + token.toLowerCase(Locale.ROOT).replace(".", "\\.") + "$");
    }

    private boolean containsMainStationAbbreviation(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.endsWith("hl.n.")
                || lower.endsWith("hl. n.")
                || lower.contains("hlavní nádraží")
                || lower.contains("hlavni nadrazi");
    }

    private String suffixAfterFirstToken(String value) {
        String clean = sanitizeStationName(value);
        int firstSpace = clean.indexOf(' ');
        if (firstSpace < 0 || firstSpace == clean.length() - 1) {
            return "";
        }
        return clean.substring(firstSpace + 1).trim();
    }

    private String commaAfterFirstToken(String value) {
        String clean = sanitizeStationName(value);
        int firstSpace = clean.indexOf(' ');
        if (firstSpace < 0 || firstSpace == clean.length() - 1) {
            return clean;
        }
        String firstToken = clean.substring(0, firstSpace);
        String suffix = clean.substring(firstSpace + 1).trim();
        return firstToken + ", " + suffix;
    }

    private String removeAccents(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private boolean aliasAlreadyEndsWithSuffix(String alias, String suffix) {
        String normalizedAlias = removeAccents(alias).toLowerCase(Locale.ROOT);
        String normalizedSuffix = removeAccents(suffix).toLowerCase(Locale.ROOT);
        return normalizedAlias.endsWith(" " + normalizedSuffix)
                || normalizedAlias.endsWith(", " + normalizedSuffix);
    }

    private boolean isSingleToken(String value) {
        return sanitizeStationName(value).split("\\s+").length == 1;
    }

}