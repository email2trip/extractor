package xyz.email2trip.common.csv;

import java.util.ArrayList;
import java.util.List;

public class CsvLineParser {

    public static List<String> parse(String line) {
        return parse(line, ',');
    }

    public static List<String> parse(String line, char separator) {
        List<String> values = new ArrayList<>();
        StringBuilder currentValue = new StringBuilder();
        boolean inQuotes = false;
        for (int index = 0; index < line.length(); index++) {
            char currentChar = line.charAt(index);
            if (currentChar == '"') {
                if (inQuotes && index + 1 < line.length() && line.charAt(index + 1) == '"') {
                    currentValue.append('"');
                    index++;
                } else {
                    inQuotes = !inQuotes;
                }
                continue;
            }
            if (currentChar == separator && !inQuotes) {
                values.add(currentValue.toString());
                currentValue.setLength(0);
                continue;
            }
            currentValue.append(currentChar);
        }
        if (inQuotes) {
            throw new IllegalArgumentException("Malformed CSV row with unclosed quotes");
        }
        values.add(currentValue.toString());
        return values;
    }

}
