package xyz.email2trip.api;

import java.util.List;

public record TripEnrichment(
        List<EnrichedFlightSegment> segments
) {
}
