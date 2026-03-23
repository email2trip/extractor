package xyz.email2trip.api;

public record AirportDetails(
        String code,
        String name,
        String city,
        String countryCode,
        String countryName,
        Double latitude,
        Double longitude,
        String homeLink,
        String wikipediaLink
) {
}
