package xyz.email2trip.pipeline;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.time.TimeAnnotations;
import edu.stanford.nlp.time.Timex;
import xyz.email2trip.model.CustomEntityType;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Pattern;

public class FlightPipeline {

	/**
	 ***********
	 * Pipeline
	 * Full List Of Annotators: https://stanfordnlp.github.io/CoreNLP/annotators.html
	 ***********
	 * - SI Tokenization https://stanfordnlp.github.io/CoreNLP/tokenize.html
	 *
	 * - NO CleanXML https://stanfordnlp.github.io/CoreNLP/cleanxml.html
	 * No es necesario porque ya lo procesamos antes
	 *
	 * - NO Document Date https://stanfordnlp.github.io/CoreNLP/docdate.html
	 *
	 * - SI Sentence Splitting https://stanfordnlp.github.io/CoreNLP/ssplit.html
	 *   As of 4.5.0, the ssplit annotator is automatically included as part of the tokenize annotator
	 *
	 * - NO Multi Word Token Expansion https://stanfordnlp.github.io/CoreNLP/mwt.html
	 *   In CoreNLP, MWT expansion is only performed for French, German, and Spanish.
	 *
	 * - SI Parts Of Speech https://stanfordnlp.github.io/CoreNLP/pos.html
	 *
	 * - SI Lemmatization https://stanfordnlp.github.io/CoreNLP/lemma.html
	 *   For instance, the word was is mapped to the word be.
	 *   Annotator "lemma" requires annotation "PartOfSpeechAnnotation". The usual requirements for this annotator are: tokenize,pos
	 *
	 * - SI Named Entity Recognition https://stanfordnlp.github.io/CoreNLP/ner.html
	 *   Annotator "ner" requires annotation "LemmaAnnotation". The usual requirements for this annotator are: tokenize,pos,lemma
	 *
	 *   - SI SUTime https://stanfordnlp.github.io/CoreNLP/sutime.html
	 *     SUTime is transparently called from the “ner” annotator, so no configuration is necessary
	 *     DATE, TIME, DURATION, MONEY, PERCENT, or NUMBER
	 *
	 * - NO? Entity Mentions https://stanfordnlp.github.io/CoreNLP/entitymentions.html
	 *
	 * - SI TokensRegexNERAnnotator https://stanfordnlp.github.io/CoreNLP/regexner.html
	 *   airport.rules
	 *   airines.rules
	 *
	 * - SI TokensRegex https://stanfordnlp.github.io/CoreNLP/tokensregex.html
	 *   pnr.tokensregex.rules
	 *
	 * - NO? Constituency Parsing https://stanfordnlp.github.io/CoreNLP/parse.html
	 *
	 * - NO? Dependency Parsing https://stanfordnlp.github.io/CoreNLP/depparse.html
	 *
	 * - NO? Coreference Resolution https://stanfordnlp.github.io/CoreNLP/coref.html
	 *
	 * - NO? RelationExtractorAnnotator https://stanfordnlp.github.io/CoreNLP/relation.html
	 *
	 * - NO? Natural Logic https://stanfordnlp.github.io/CoreNLP/natlog.html
	 *
	 * - NO? OpenIE https://stanfordnlp.github.io/CoreNLP/openie.html
	 *
	 * - NO? Entity Linking https://stanfordnlp.github.io/CoreNLP/entitylink.html
	 *   Uses a dictionary to match entity mention text to a specific entity in Wikipedia.
	 *
	 * - NO? KBP https://stanfordnlp.github.io/CoreNLP/kbp.html
	 *
	 * - NO? Quote Extraction And Attribution https://stanfordnlp.github.io/CoreNLP/quote.html
	 *
	 * - NO? Sentiment https://stanfordnlp.github.io/CoreNLP/sentiment.html
	 *
	 * - NO? TrueCaseAnnotator https://stanfordnlp.github.io/CoreNLP/truecase.html
	 *
	 * - NO? UDFeatureAnnotator https://stanfordnlp.github.io/CoreNLP/udfeats.html
	 *
	 */
	public static CoreDocument annotateText(String text) {
		// Fixed Transformation before the pipeline
		// Para que AA 3941 sea AA3941 (Mails de Reminders de Checkin de AA como flight_011.eml)
		 text = normalizeFlightNumbers(text);

		// Build Pipeline
		Properties props = loadPipelineProperties();
		StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
		// Create a document object
		CoreDocument doc = new CoreDocument(text);
		// Annotate
		pipeline.annotate(doc);

		// Debug relevant flight fields
		printFlightEntities(doc);

		return doc;
	}

	private static Properties loadPipelineProperties() {
		Properties props = new Properties();
		try (InputStream inputStream = FlightPipeline.class.getClassLoader()
				.getResourceAsStream("flight-pipeline.properties")) {
			if (inputStream == null) {
				throw new IllegalStateException("Missing resource: flight-pipeline.properties");
			}
			props.load(inputStream);
			return props;
		} catch (IOException exception) {
			throw new IllegalStateException("Failed to load flight-pipeline.properties", exception);
		}
	}

	private static String normalizeFlightNumbers(String text) {
		Pattern FLIGHT_NUMBER_WITH_HYPHEN_SEPARATOR =
				Pattern.compile("\\b([A-Z][A-Z0-9]|[0-9][A-Z]|[A-Z][0-9])\\s*[-–]\\s*(\\d{2,4})\\b");
		Pattern FLIGHT_NUMBER_WITH_SPACE_SEPARATOR =
				Pattern.compile("\\b([A-Z][A-Z0-9]|[0-9][A-Z]|[A-Z][0-9])\\s+(\\d{2,4})\\b");
		String normalizedText = FLIGHT_NUMBER_WITH_HYPHEN_SEPARATOR.matcher(text).replaceAll("$1$2");
		return FLIGHT_NUMBER_WITH_SPACE_SEPARATOR.matcher(normalizedText).replaceAll("$1$2");
	}

	private static void printFlightEntities(CoreDocument doc) {
		// POS
		// NNP words
//        IO.println("NNP Words");
//        for (CoreLabel tok : doc.tokens()) {
//            if(tok.tag().equals("NNP")) {
//                IO.print("%s\t".formatted(tok.word()));
//            }
//        }
//        IO.println();

		// NER: Accessing Entity Confidences
		// Para PERSON nos quedamos con la de mayor valor de confidence
		CoreEntityMention personEm = findPassengerEntity(doc);

		// Imprimimos un emoji al principio para identificar entidad que nos interesa
		for (CoreEntityMention em : doc.entityMentions()) {
			try {
				CustomEntityType customEntityType = CustomEntityType.valueOf(em.entityType());
				switch (customEntityType) {
					case AIRPORT_CODE:
					case AIRPORT_NAME:
					case AIRLINE_NAME:
					case FLIGHT_NUMBER:
					case PNR_CODE:
						IO.print(customEntityType.getDisplay());
						break;
					case PERSON:
						if(em.equals(personEm)) {
							IO.print(customEntityType.getDisplay());
						}
						break;
					case DATE:
					case TIME:
						String normalizedTemporalValue = normalizedTemporalValue(em);
						if (normalizedTemporalValue == null) {
							IO.print("X");
						} else {
							IO.print("%s %s".formatted(customEntityType.getDisplay(), normalizedTemporalValue));
						}
						break;
					default:
						break;
				}
			} catch (Exception ex) {
				// Entidad no conocida
			}
			IO.print("\tEntity: \t%s\t%s\n".formatted(em.text(), em.entityType()));
		}
	}

	private static String normalizedTemporalValue(CoreEntityMention entityMention) {
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		if (timex == null || timex.value() == null || timex.value().isBlank()) {
			return null;
		}
		return timex.value();
	}

	private static CoreEntityMention findPassengerEntity(CoreDocument doc) {
		CoreEntityMention personEm = null;
		for (CoreEntityMention em : doc.entityMentions()) {
			if(em.entityType().equals("PERSON")) {
//                IO.println(em.text() + "\t" + em.entityTypeConfidences());
				if(personEm == null ||
						(em.entityTypeConfidences().get("PERSON") != null && em.entityTypeConfidences().get("PERSON") > personEm.entityTypeConfidences().get("PERSON"))) {
					personEm = em;
				}
			}
		}
		return personEm;
	}

}
