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

import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public class PipelineTest {

    // https://amadeus.com/en/travel-glossary/passenger-name-record
    // https://en.wikipedia.org/wiki/Passenger_name_record
    // TODO Migrate Java Predicate to Standford NLP TokensRegex
    private static final Pattern PNR_PATTERN = Pattern.compile("^[A-Z0-9]{6}$");

    /**
     * An example of performing tokenization with Stanford CoreNLP
     * https://www.baeldung.com/java-nlp-libraries
     */
    @Test
    void givenSampleText_whenTokenize_thenExpectedTokensReturned() {
        String text = "The german shepard display an act of kindness";
        List<String> tokens = getMatchedElements(text, _ -> true);
        Assertions.assertEquals("The german shepard display an act of kindness", String.join(" ", tokens));
    }

    @Test
    void extractBookingFromText() {
        String text = "Your Message Subject or Title Booking Confirmation Booking Reference: ABC123" +
                " Date of issue: 17 Oct, 2021 Select Seats Check in Manage my booking " +
                "Thank you for choosing Air Canada. " +
                "Below are your flight details and other useful information for your trip.";
        List<String> tokens = getMatchedElements(text, word -> PNR_PATTERN.matcher(word).matches());
        Assertions.assertLinesMatch(List.of("ABC123"), tokens);
    }

    @Test
    void extractBookingFromEML() {
        Email email = EmailConverter.emlToEmail(Paths.get(EmailParserTest.EML_FILE).toFile());
        String eml = email.getHTMLText();
        Assertions.assertNotNull(eml);
        Document doc = Jsoup.parse(eml);
        String text = doc.text();
        List<String> tokens = getMatchedElements(text, word -> PNR_PATTERN.matcher(word).matches());
        Assertions.assertLinesMatch(List.of("1ABCDE", "AC8633"), tokens);
    }

    /**
     ***********
     * Pipeline
     ***********
     * - SI Tokenization https://stanfordnlp.github.io/CoreNLP/tokenize.html
     *
     * - NO CleanXML https://stanfordnlp.github.io/CoreNLP/cleanxml.html
     * No es necesario porque ya lo procesamos antes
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
     * - Named Entity Recognition https://stanfordnlp.github.io/CoreNLP/ner.html
     *   Annotator "ner" requires annotation "LemmaAnnotation". The usual requirements for this annotator are: tokenize,pos,lemma
     *
     * - SUTime https://stanfordnlp.github.io/CoreNLP/sutime.html
     *   Temporal type	Example
     *   DATE	February 4th, 2019
     *   TIME	4:00pm
     *   DURATION	15 years
     *   SET	Every 3rd Wednesday
     *
     * - TokensRegex // TODO
     *   https://stanfordnlp.github.io/CoreNLP/ner.html#additional-tokensregex-rules
     *   https://stanfordnlp.github.io/CoreNLP/tokensregex.html
     */
    static List<String> getMatchedElements(String text, Predicate<String> matcher) {
        // set up pipeline properties
        Properties props = new Properties();
        // set the list of annotators to run
        props.setProperty("annotators", "tokenize, pos, lemma, ner");
        // example of how to customize the PTBTokenizer
        // props.setProperty("tokenize.options", "americanize=true");
        props.setProperty("tokenize.language", "en");
        props.setProperty("tokenize.verbose", "true");
        // props.setProperty("ssplit.isOneSentence", "false");
        // https://stanfordnlp.github.io/CoreNLP/ner.html#additional-tokensregexner-rules
        // https://nlp.stanford.edu/software/regexner.html
        // - The first field has text to match
        // - the second field has the entity category to assign
        // - third tab-separated column, which contains a comma-separated list of entity types that can be overwritten
        // - The fourth column can be used to give rules a priority
        // airport.rules Todos los códigos IATA obtenidos de https://ourairports.com/data/
        // airlines.rules Todos los códigos de aerolíneas obtenidos de https://openflights.org/data.php
        // https://nlp.stanford.edu/software/tokensregex.html
        props.setProperty(
                "ner.additional.regexner.mapping",
                "src/main/resources/mail/airports.rules,src/main/resources/mail/airlines.rules"
        );
        // Necesitamos que sea case-sensitive sino conectores como "can" y "for" se mapean a los aeropuertos CAN y FOR
        // If true, case is ignored for all patterns in all files. Default false
        props.setProperty("ner.additional.regexner.ignorecase", "false");

        // Additional TokensRegex Rules
        // TODO look-up for terms like "booking number" or "reservation code"
        // build pipeline
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        // create a document object
        CoreDocument doc = new CoreDocument(text);
        // annotate
        pipeline.annotate(doc);

        // POS
        // NNP words
//        IO.println("NNP Words");
//        for (CoreLabel tok : doc.tokens()) {
//            if(tok.tag().equals("NNP")) {
//                IO.print("%s\t".formatted(tok.word()));
//            }
//        }
//        IO.println();

        // display tokens
        List<String> tokens = new ArrayList<>();
        for (CoreSentence sent : doc.sentences()) {
//            System.out.printf("Sentence: %s%n", sent.text());
            // display tokens
            for (CoreLabel tok : sent.tokens()) {
//                System.out.printf("Word: %s\t%s\t%s%n", tok.word(), tok.lemma(), tok.tag());
                String word = tok.word();
                if (matcher.test(word)) {
                    tokens.add(word);
                }
            }
        }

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

        for (CoreEntityMention em : doc.entityMentions()) {
            // Imprimimos un emoji al principio para identificar entidad que nos interesa
            switch (em.entityType()) {
                case "AIRPORT_CODE":
                    IO.print("🛄");
                    break;
                case "FLIGHT_NUMBER":
                    IO.print("✈️");
                    break;
                case "PERSON":
                    if(em.equals(personEm)) {
                        IO.print("😃");
                    }
                    break;
                case "DATE":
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
            IO.print("\tEntity: \t%s\t%s\n".formatted(em.text(), em.entityType()));
        }
        return tokens;
    }

}
