package xyz.email2trip.common.train;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class TrainStationNameUtils {

    public static Set<String> aliasVariants(String stationName, String alias) {
        return aliasVariants(stationName, alias, true);
    }

    public static Set<String> aliasVariants(String stationName, String alias, boolean includeBareAlias) {
        Set<String> variants = new LinkedHashSet<>();
        String cleanStationName = sanitizeStationName(stationName);
        String cleanAlias = sanitizeStationName(alias);
        if (cleanAlias == null || cleanAlias.isBlank()) {
            return variants;
        }
        if (includeBareAlias) {
            variants.add(cleanAlias);
        }

        String aliasWithoutAccents = removeAccents(cleanAlias);
        if (includeBareAlias && !aliasWithoutAccents.equals(cleanAlias)) {
            variants.add(aliasWithoutAccents);
        }

        if (endsWithToken(cleanStationName, "Hbf") && !cleanAlias.equals(cleanStationName)) {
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

        if (containsMainStationAbbreviation(cleanStationName) && !cleanAlias.equals(cleanStationName)) {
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

        String stationSuffix = suffixAfterFirstToken(cleanStationName);
        if (!stationSuffix.isBlank()
                && !cleanAlias.equals(cleanStationName)
                && isSingleToken(cleanAlias)
                && !aliasAlreadyEndsWithSuffix(cleanAlias, stationSuffix)) {
            addSuffixVariants(variants, cleanAlias, stationSuffix);
            String suffixWithoutAccents = removeAccents(stationSuffix);
            if (!suffixWithoutAccents.equals(stationSuffix)) {
                addSuffixVariants(variants, cleanAlias, suffixWithoutAccents);
            }
            if (!aliasWithoutAccents.equals(cleanAlias)) {
                addSuffixVariants(variants, aliasWithoutAccents, stationSuffix);
                if (!suffixWithoutAccents.equals(stationSuffix)) {
                    addSuffixVariants(variants, aliasWithoutAccents, suffixWithoutAccents);
                }
            }
        }

        String commaVariant = commaAfterFirstToken(cleanStationName);
        if (!commaVariant.equals(cleanStationName)) {
            variants.add(commaVariant);
        }
        return variants;
    }

    public static String sanitizeStationName(String stationName) {
        String normalizedStationName = cleanTextValue(stationName);
        if (normalizedStationName == null) {
            return "";
        }
        return normalizedStationName
                .replaceAll("\\s*\\([^)]*\\)", "")
                .replaceAll("(?<=\\p{L})-(?=\\p{L})", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public static String normalizeLookupName(String value) {
        if (value == null) {
            return null;
        }
        return removeAccents(value)
                .replaceAll("\\bGl\\.\\s*\\d+(?:-\\d+)?\\b", "")
                .replaceAll("[^\\p{Alnum}]+", " ")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    public static String removeAccents(String value) {
        if (value == null) {
            return null;
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    public static boolean isSingleToken(String value) {
        String clean = sanitizeStationName(value);
        return clean != null && !clean.isBlank() && !clean.contains(" ");
    }

    public static String suffixAfterFirstToken(String value) {
        String clean = sanitizeStationName(value);
        if (clean == null) {
            return "";
        }
        int firstSpace = clean.indexOf(' ');
        if (firstSpace < 0 || firstSpace == clean.length() - 1) {
            return "";
        }
        return clean.substring(firstSpace + 1).trim();
    }

    public static String commaAfterFirstToken(String value) {
        String clean = sanitizeStationName(value);
        if (clean == null) {
            return "";
        }
        int firstSpace = clean.indexOf(' ');
        if (firstSpace < 0 || firstSpace == clean.length() - 1) {
            return clean;
        }
        String firstToken = clean.substring(0, firstSpace);
        String suffix = clean.substring(firstSpace + 1).trim();
        return firstToken + ", " + suffix;
    }

    public static boolean endsWithToken(String value, String token) {
        if (value == null) {
            return false;
        }
        return value.toLowerCase(Locale.ROOT)
                .matches(".*(?:^|\\s)" + token.toLowerCase(Locale.ROOT).replace(".", "\\.") + "$");
    }

    private static void addSuffixVariants(Set<String> variants, String alias, String suffix) {
        if (alias == null || alias.isBlank()) {
            return;
        }
        variants.add(alias + " " + suffix);
        variants.add(alias + ", " + suffix);
    }

    private static boolean containsMainStationAbbreviation(String value) {
        if (value == null) {
            return false;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.endsWith("hl.n.")
                || lower.endsWith("hl. n.")
                || lower.contains("hlavní nádraží")
                || lower.contains("hlavni nadrazi");
    }

    private static boolean aliasAlreadyEndsWithSuffix(String alias, String suffix) {
        String normalizedAlias = removeAccents(alias).toLowerCase(Locale.ROOT);
        String normalizedSuffix = removeAccents(suffix).toLowerCase(Locale.ROOT);
        return normalizedAlias.endsWith(" " + normalizedSuffix)
                || normalizedAlias.endsWith(", " + normalizedSuffix);
    }

    private static String cleanTextValue(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "\\N".equals(trimmed)) {
            return null;
        }
        return trimmed;
    }

}
