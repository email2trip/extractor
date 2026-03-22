package xyz.email2trip.api;

public record AirlineDetails(
        String code,
        String name,
        String alias,
        String country,
        String countryCode
) {
}
