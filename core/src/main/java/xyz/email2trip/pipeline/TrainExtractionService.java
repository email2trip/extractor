package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import xyz.email2trip.model.TrainExtractionResult;
import xyz.email2trip.utils.EmailTextExtractor;

import java.nio.file.Path;

public class TrainExtractionService {

	public static TrainPipelineResult extractFromText(String text) {
		CoreDocument coreDocument = TrainPipeline.annotateText(text);
		TrainExtractionResult extraction = TrainExtractionResult.from(coreDocument);
		return new TrainPipelineResult(text, coreDocument, extraction);
	}

	public static TrainPipelineResult extractFromEml(Path emlPath) {
		String text = EmailTextExtractor.extractVisibleText(emlPath);
		return extractFromText(text);
	}

}
