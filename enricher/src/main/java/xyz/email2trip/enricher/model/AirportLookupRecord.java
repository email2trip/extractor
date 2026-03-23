package xyz.email2trip.enricher.model;

public record AirportLookupRecord(
        String iataCode,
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
