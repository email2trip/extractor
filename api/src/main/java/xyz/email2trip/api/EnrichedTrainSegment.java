package xyz.email2trip.api;

public record EnrichedTrainSegment(
        String trainNumber,
        String originStation,
        Double originLatitude,
        Double originLongitude,
        String originCity,
        String originCountryCode,
        String originCountryName,
        String destinationStation,
        Double destinationLatitude,
        Double destinationLongitude,
        String destinationCity,
        String destinationCountryCode,
        String destinationCountryName,
        String departureDate,
        String departureTime
) {
}
