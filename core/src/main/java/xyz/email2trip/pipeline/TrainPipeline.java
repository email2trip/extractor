package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.time.TimeAnnotations;
import edu.stanford.nlp.time.Timex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.email2trip.model.CustomEntityType;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class TrainPipeline {

	private static final Logger LOGGER = LoggerFactory.getLogger(TrainPipeline.class);
	private static final StanfordCoreNLP PIPELINE = new StanfordCoreNLP(loadPipelineProperties());
	private static final Object PIPELINE_MONITOR = new Object();

	public static CoreDocument annotateText(String text) {
		CoreDocument doc = new CoreDocument(text);
		synchronized (PIPELINE_MONITOR) {
			PIPELINE.annotate(doc);
		}
		logTrainEntities(doc);
		return doc;
	}

	private static Properties loadPipelineProperties() {
		Properties props = new Properties();
		try (InputStream inputStream = TrainPipeline.class.getClassLoader()
				.getResourceAsStream("train-pipeline.properties")) {
			if (inputStream == null) {
				throw new IllegalStateException("Missing resource: train-pipeline.properties");
			}
			props.load(inputStream);
			return props;
		} catch (IOException exception) {
			throw new IllegalStateException("Failed to load train-pipeline.properties", exception);
		}
	}

	private static void logTrainEntities(CoreDocument doc) {
		if (!LOGGER.isDebugEnabled()) {
			return;
		}
		for (CoreEntityMention em : doc.entityMentions()) {
			try {
				CustomEntityType customEntityType = CustomEntityType.valueOf(em.entityType());
				switch (customEntityType) {
					case TRAIN_STATION:
					case TRAIN_NUMBER:
					case TRAIN_TICKET_CODE:
					case PERSON:
						LOGGER.debug("{}\tEntity:\t{}\t{}", customEntityType.getDisplay(), em.text(), em.entityType());
						break;
					case DATE:
					case TIME:
						String normalizedTemporalValue = normalizedTemporalValue(em);
						if (normalizedTemporalValue == null) {
							LOGGER.debug("X\tEntity:\t{}\t{}", em.text(), em.entityType());
						} else {
							LOGGER.debug("{} {}\tEntity:\t{}\t{}",
									customEntityType.getDisplay(), normalizedTemporalValue, em.text(), em.entityType());
						}
						break;
					default:
						break;
				}
			} catch (Exception ex) {
				// Entidad no conocida
			}
		}
	}

	private static String normalizedTemporalValue(CoreEntityMention entityMention) {
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		if (timex == null || timex.value() == null || timex.value().isBlank()) {
			return null;
		}
		return timex.value();
	}

}
