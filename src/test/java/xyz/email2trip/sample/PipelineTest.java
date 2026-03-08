package xyz.email2trip.sample;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.time.TimeAnnotations;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;
import xyz.email2trip.model.CustomEntityType;

import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;

public class PipelineTest {

    /**
     * An example of performing tokenization with Stanford CoreNLP
     * https://www.baeldung.com/java-nlp-libraries
     */
    @Test
    void givenSampleText_whenTokenize_thenExpectedTokensReturned() {
        String text = "The german shepard display an act of kindness";
        List<String> tokens = getTokenTexts(annotateText(text));
        Assertions.assertEquals("The german shepard display an act of kindness", String.join(" ", tokens));
    }

    @Test
    void extractBookingFromVisibleTextOfEmail() {
        String text =
                """
				Air Canada
				Booking Confirmation
				Booking reference
				1ABCDE
				Date of issue: 25 Jun, 2022
				Select Seats Check in Manage my booking
				Thank you for choosing Air Canada. Below are your flight details and other useful information for your trip.
				Passengers Martin Miles Young Ticket no.: 1234567890123 Seats LGA - YUL	2A
				Depart  •  Sun 17 Jul, 2022 Business Class (flexible) New York LGA 08:35 LaGuardia, Terminal B
				Montréal YUL 09:59 Montréal-Trudeau Int. Quebec AC8633 1hr 24m Business (I) Operated by: Air Canada Express - Jazz E175 | Wi-FiWi-Fi
				Your privacy is important to us. To learn how Air Canada collects, uses and protects the personal information you provide, please view our Privacy Policy.
				""";
        CoreDocument doc = annotateText(text);
        Assertions.assertLinesMatch(List.of("1ABCDE"), getEntityTexts(doc, CustomEntityType.PNR_CODE));
        Assertions.assertLinesMatch(List.of("Martin Miles Young"), getEntityTexts(doc, CustomEntityType.PERSON));
        Assertions.assertEquals(Set.of("LGA", "YUL"), Set.copyOf(getEntityTexts(doc, CustomEntityType.AIRPORT_CODE)));
        Assertions.assertLinesMatch(List.of("AC8633"), getEntityTexts(doc, CustomEntityType.FLIGHT_NUMBER));
    }

    @Test
    void extractBookingFromEML001() {
        Email email = EmailConverter.emlToEmail(Paths.get(EmailParserTest.EML_FILE).toFile());
        String eml = email.getHTMLText();
        Assertions.assertNotNull(eml);
        Document emlDoc = Jsoup.parse(eml);
        String text = emlDoc.text();
        CoreDocument doc = annotateText(text);
        Assertions.assertLinesMatch(List.of("1ABCDE"), getEntityTexts(doc, CustomEntityType.PNR_CODE));
        // TODO Aparecen más de una persona, quedarnos solo con la de mayor confidence
        Assertions.assertTrue(getEntityTexts(doc, CustomEntityType.PERSON).contains("Martin Miles Young"));
        Assertions.assertEquals(Set.of("LGA", "YUL"), Set.copyOf(getEntityTexts(doc, CustomEntityType.AIRPORT_CODE)));
        Assertions.assertLinesMatch(List.of("AC8633"), getEntityTexts(doc, CustomEntityType.FLIGHT_NUMBER));
    }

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
    static CoreDocument annotateText(String text) {
        Properties props = new Properties();
        // set the list of annotators to run
        props.setProperty("annotators", "tokenize, pos, lemma, ner");
        // example of how to customize the PTBTokenizer
        props.setProperty("tokenize.language", "en");
        props.setProperty("tokenize.verbose", "true");
        // props.setProperty("ssplit.isOneSentence", "false");

        // Additional TokensRegexNER Rules
        // https://nlp.stanford.edu/software/regexner.html
        // - The first field has text to match
        // - the second field has the entity category to assign
        // - third tab-separated column, which contains a comma-separated list of entity types that can be overwritten
        // - The fourth column can be used to give rules a priority
        // airport.rules Todos los códigos IATA obtenidos de https://ourairports.com/data/
        // airlines.rules Todos los códigos de aerolíneas obtenidos de https://openflights.org/data.php
        props.setProperty(
                "ner.additional.regexner.mapping",
                "src/main/resources/mail/airports.rules,src/main/resources/mail/airlines.rules"
        );
        // Necesitamos que sea case-sensitive sino conectores como "can" y "for" se mapean a los aeropuertos CAN y FOR
        // If true, case is ignored for all patterns in all files. Default false
        props.setProperty("ner.additional.regexner.ignorecase", "false");

        // Additional TokensRegex Rules
        // https://nlp.stanford.edu/software/tokensregex.html
        // PNR: Buscamos un alfanumérico de 6 caracteres pero con contexto (luego de "Booking reference" o similar)
        // sino se puede confundir con el Flight Code que es 2 letras y 4 números
        props.setProperty(
                "ner.additional.tokensregex.rules",
                "src/main/resources/mail/pnr.tokensregex.rules");

        // build pipeline
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        // create a document object
        CoreDocument doc = new CoreDocument(text);
        // annotate
        pipeline.annotate(doc);

        // Debug
        printFlightEntities(doc);

        return doc;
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
        CoreEntityMention personEm = null;
        for (CoreEntityMention em : doc.entityMentions()) {
            if(em.entityType().equals("PERSON")) {
//                IO.println(em.text() + "\t" + em.entityTypeConfidences());
                if(personEm == null || em.entityTypeConfidences().get("PERSON") > personEm.entityTypeConfidences().get("PERSON")) {
                    personEm = em;
                }
            }
        }

        // Imprimimos un emoji al principio para identificar entidad que nos interesa
        for (CoreEntityMention em : doc.entityMentions()) {
            try {
                CustomEntityType customEntityType = CustomEntityType.valueOf(em.entityType());
                switch (customEntityType) {
                    case AIRPORT_CODE:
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
                        try {
                            Instant instant = em.coreMap().get(TimeAnnotations.TimexAnnotation.class).getDate().toInstant();
                            LocalDateTime localDateTime = LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
                            IO.print("📅 %s".formatted(localDateTime));
                        } catch (UnsupportedOperationException ex) {
                            IO.print("X");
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

    private static List<String> getTokenTexts(CoreDocument doc) {
        List<String> tokens = new ArrayList<>();
        for (CoreSentence sent : doc.sentences()) {
            for (CoreLabel tok : sent.tokens()) {
                tokens.add(tok.word());
            }
        }
        return tokens;
    }

    private static List<String> getEntityTexts(CoreDocument doc, CustomEntityType entityType) {
        return doc.entityMentions().stream()
                .filter(entityMention -> entityType.toString().equals(entityMention.entityType()))
                .map(CoreEntityMention::text)
                .toList();
    }

}
