package xyz.email2trip.enricher.model;

public record TrainStopLookupRecord(
        String id,
        String name,
        Double latitude,
        Double longitude
) {
}
