package xyz.email2trip.api;

public record EnrichedFlightSegment(
        String flightNumber,
        String departureDate,
        String departureTime,
        AirportDetails departureAirport,
        AirportDetails arrivalAirport,
        AirlineDetails airline
) {
}
