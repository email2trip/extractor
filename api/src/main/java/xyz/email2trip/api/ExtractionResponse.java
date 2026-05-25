package xyz.email2trip.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.TrainExtractionResult;
import xyz.email2trip.pipeline.FlightPipelineResult;
import xyz.email2trip.pipeline.TrainPipelineResult;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ExtractionResponse(
        TripType tripType,
        String text,
        FlightExtractionResult extraction,
        TripEnrichment enrichment,
        TrainExtractionResult trainExtraction,
        TrainTripEnrichment trainEnrichment
) {

    public static ExtractionResponse from(FlightPipelineResult pipelineResult, TripEnrichment enrichment) {
        return new ExtractionResponse(TripType.FLIGHT, pipelineResult.text(), pipelineResult.extraction(), enrichment, null, null);
    }

    public static ExtractionResponse from(TrainPipelineResult pipelineResult, TrainTripEnrichment enrichment) {
        return new ExtractionResponse(TripType.TRAIN, pipelineResult.text(), null, null, pipelineResult.extraction(), enrichment);
    }

}
