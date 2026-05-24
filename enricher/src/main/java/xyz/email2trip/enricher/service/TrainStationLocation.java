package xyz.email2trip.enricher.service;

public record TrainStationLocation(
        String city,
        String countryCode,
        String countryName
) {
}
