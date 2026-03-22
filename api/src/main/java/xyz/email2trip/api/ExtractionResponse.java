package xyz.email2trip.api;

import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.pipeline.FlightPipelineResult;

public record ExtractionResponse(
        String text,
        FlightExtractionResult extraction
) {

    public static ExtractionResponse from(FlightPipelineResult pipelineResult) {
        return new ExtractionResponse(pipelineResult.text(), pipelineResult.extraction());
    }

}
