package xyz.email2trip.api;

import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.pipeline.FlightPipelineResult;

public record ExtractionResponse(
        String text,
        FlightExtractionResult extraction,
        TripEnrichment enrichment
) {

    public static ExtractionResponse from(FlightPipelineResult pipelineResult, TripEnrichment enrichment) {
        return new ExtractionResponse(pipelineResult.text(), pipelineResult.extraction(), enrichment);
    }

}
