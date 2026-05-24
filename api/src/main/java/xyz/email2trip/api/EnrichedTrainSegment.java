package xyz.email2trip.api;

public record EnrichedTrainSegment(
        String originStation,
        Double originLatitude,
        Double originLongitude,
        String destinationStation,
        Double destinationLatitude,
        Double destinationLongitude,
        String departureDate,
        String departureTime
) {
}
