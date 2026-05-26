package xyz.email2trip.server.trip;

import java.time.LocalDate;
import java.time.LocalTime;

final class TripTemporalValues {

    private TripTemporalValues() {
    }

    static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalDate.parse(value);
    }

    static LocalTime parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return LocalTime.parse(value);
    }

    static String format(LocalDate value) {
        return value == null ? null : value.toString();
    }

    static String format(LocalTime value) {
        return value == null ? null : value.toString();
    }

}
