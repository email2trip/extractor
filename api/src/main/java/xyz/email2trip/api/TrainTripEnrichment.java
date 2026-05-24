package xyz.email2trip.api;

import java.util.List;

public record TrainTripEnrichment(
        List<EnrichedTrainSegment> segments
) {
}
