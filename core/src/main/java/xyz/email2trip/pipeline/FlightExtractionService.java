package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.utils.EmailTextExtractor;

import java.nio.file.Path;

public class FlightExtractionService {

	public static FlightPipelineResult extractFromText(String text) {
		CoreDocument coreDocument = FlightPipeline.annotateText(text);
		FlightExtractionResult extraction = FlightExtractionResult.from(coreDocument);
		return new FlightPipelineResult(text, coreDocument, extraction);
	}

	public static FlightPipelineResult extractFromEml(Path emlPath) {
		String text = EmailTextExtractor.extractVisibleText(emlPath);
		return extractFromText(text);
	}

	public static String extractFromEmlAsJson(Path emlPath) {
		return FlightExtractionJsonSerializer.toJson(extractFromEml(emlPath).extraction());
	}

}
