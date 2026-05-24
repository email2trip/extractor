package xyz.email2trip.sample;

import edu.stanford.nlp.pipeline.CoreDocument;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import xyz.email2trip.model.CustomEntityType;
import xyz.email2trip.model.TrainExtractionResult;
import xyz.email2trip.pipeline.TrainPipeline;
import xyz.email2trip.pipeline.TrainExtractionService;
import xyz.email2trip.utils.EmailTextExtractor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class TrainExtractionTest {

	private static final Path TRAIN_EML = Path.of("../../dataset/data/raw/train_001.eml");

	@Test
	void extractBookingFromEML() {
		Assumptions.assumeTrue(Files.exists(TRAIN_EML), "Dataset email is not available.");
		String text = EmailTextExtractor.extractVisibleText(TRAIN_EML);
		CoreDocument coreDocument = TrainPipeline.annotateText(text);
		IO.println(coreDocument);
	}

}
