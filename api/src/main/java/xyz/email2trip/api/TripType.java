package xyz.email2trip.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum TripType {
    FLIGHT,
    TRAIN;

    @JsonCreator
    public static TripType fromValue(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @JsonValue
    public String value() {
        return toString().toLowerCase(Locale.ROOT);
    }

    public boolean isTrain() {
        return this == TRAIN;
    }

    public boolean isFlight() {
        return this == FLIGHT;
    }
}
