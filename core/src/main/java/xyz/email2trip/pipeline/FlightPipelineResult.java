package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import xyz.email2trip.model.FlightExtractionResult;

public record FlightPipelineResult(
		String text,
		CoreDocument coreDocument,
		FlightExtractionResult extraction
) {
}
