package xyz.email2trip.api;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public record TripSummaryResponse(
        Long id,
        TripType tripType,
        String name,
        String startDate,
        String endDate,
        String finalDestinationCity,
        String finalDestinationCountryCode,
        String finalDestinationCountry,
        int segmentCount,
        int savedRecommendationCount
) {

    private static final DateTimeFormatter PRETTY_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);

    public String prettyDateRange() {
        return prettyDate(startDate) + " -> " + prettyDate(endDate);
    }

    public String destinationLabel() {
        if (tripType != null && tripType.isTrain()
                && (finalDestinationCity == null || finalDestinationCity.isBlank())
                && (finalDestinationCountry == null || finalDestinationCountry.isBlank())) {
            return "Train trip";
        }
        String city = finalDestinationCity == null || finalDestinationCity.isBlank()
                ? "Unknown destination"
                : finalDestinationCity;
        if (finalDestinationCountry == null || finalDestinationCountry.isBlank()) {
            return city;
        }
        return city + " · " + finalDestinationCountry;
    }

    public String destinationFlag() {
        if (finalDestinationCountryCode == null || finalDestinationCountryCode.length() != 2) {
            return "";
        }
        int baseRegionalIndicator = 0x1F1E6;
        String upperCode = finalDestinationCountryCode.toUpperCase(Locale.ROOT);
        return new StringBuilder()
                .appendCodePoint(baseRegionalIndicator + upperCode.charAt(0) - 'A')
                .appendCodePoint(baseRegionalIndicator + upperCode.charAt(1) - 'A')
                .toString();
    }

    private String prettyDate(String value) {
        if (value == null || value.isBlank()) {
            return "Unknown";
        }
        try {
            return LocalDate.parse(value).format(PRETTY_DATE_FORMATTER);
        } catch (DateTimeParseException ignored) {
            return value;
        }
    }

}
