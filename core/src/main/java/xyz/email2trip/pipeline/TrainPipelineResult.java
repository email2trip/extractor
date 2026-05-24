package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import xyz.email2trip.model.TrainExtractionResult;

public record TrainPipelineResult(
		String text,
		CoreDocument coreDocument,
		TrainExtractionResult extraction
) {
}
