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
        Assertions.assertLinesMatch(List.of("ABC123", "AC8633", "AC8633"), tokens);
    }

    /**
     ***********
     * Pipeline
     ***********
     * - Tokenization https://stanfordnlp.github.io/CoreNLP/tokenize.html
     *
     * - Sentence Splitting https://stanfordnlp.github.io/CoreNLP/ssplit.html
     *   As of 4.5.0, the ssplit annotator is automatically included as part of the tokenize annotator
     *
     * - Parts Of Speech https://stanfordnlp.github.io/CoreNLP/pos.html
     *
     * - Lemmatization https://stanfordnlp.github.io/CoreNLP/lemma.html
     *   Annotator "lemma" requires annotation "PartOfSpeechAnnotation". he usual requirements for this annotator are: tokenize,pos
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
        props.setProperty("ssplit.isOneSentence", "true"); // Por ahora una sola oración
        // https://stanfordnlp.github.io/CoreNLP/ner.html#additional-tokensregexner-rules
        // https://nlp.stanford.edu/software/regexner.html
        // - The first field has text to match
        // - the second field has the entity category to assign
        // - third tab-separated column, which contains a comma-separated list of entity types that can be overwritten
        // - The fourth column can be used to give rules a priority
        // TODO flight.rules complete from IATA dataset
        props.setProperty("ner.additional.regexner.mapping", "src/main/resources/mail/flight.rules");
        props.setProperty("ner.additional.regexner.ignorecase", "true");
        // Additional TokensRegex Rules
        // TODO look-up for terms like "booking number" or "reservation code"
        // build pipeline
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        // create a document object
        CoreDocument doc = new CoreDocument(text);
        // annotate
        pipeline.annotate(doc);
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
        for (CoreEntityMention em : doc.entityMentions()) {
            if (em.entityType().equals("AIRPORT_CODE")) {
                System.out.print("🛄");
            } else if(em.entityType().equals("DATE")) {
                try {
                    Instant instant = em.coreMap().get(TimeAnnotations.TimexAnnotation.class).getDate().toInstant();
                    LocalDateTime localDateTime = LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
                    System.out.printf("📅 %s 📅", localDateTime);
                } catch (UnsupportedOperationException ex) {
                    System.out.print("X");
                }
            }
            System.out.printf("\tEntity: \t%s\t%s\n", em.text(), em.entityType());
        }
        return tokens;
    }

}
