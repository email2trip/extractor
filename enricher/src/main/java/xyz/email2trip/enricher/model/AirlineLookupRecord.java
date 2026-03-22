package xyz.email2trip.enricher.model;

public record AirlineLookupRecord(
        String code,
        String name,
        String alias,
        String country
) {
}
