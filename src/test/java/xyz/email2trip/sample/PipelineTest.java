package xyz.email2trip.sample;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class PipelineTest {

    // https://amadeus.com/en/travel-glossary/passenger-name-record
    // https://en.wikipedia.org/wiki/Passenger_name_record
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
     * Pipeline
     * - Tokenization https://stanfordnlp.github.io/CoreNLP/tokenize.html
     *
     * - Sentence Splitting https://stanfordnlp.github.io/CoreNLP/ssplit.html
     *   As of 4.5.0, the ssplit annotator is automatically included as part of the tokenize annotator
     *
     * - Named Entity Recognition // TODO
     *
     * - SUTime // TODO
     *
     * - TokensRegex // TODO
     */
    static List<String> getMatchedElements(String text, Predicate<String> matcher) {
        // set up pipeline properties
        Properties props = new Properties();
        // set the list of annotators to run
        props.setProperty("annotators", "tokenize");
        // example of how to customize the PTBTokenizer
        // props.setProperty("tokenize.options", "americanize=true");
        props.setProperty("tokenize.language", "en");
        props.setProperty("tokenize.verbose", "true");
        props.setProperty("ssplit.isOneSentence", "true"); // Por ahora una sola oración
        // build pipeline
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        // create a document object
        CoreDocument doc = new CoreDocument(text);
        // annotate
        pipeline.annotate(doc);
        // display tokens
        List<String> tokens = new ArrayList<>();
        for (CoreSentence sent : doc.sentences()) {
            System.out.printf("Sentence: %s%n", sent.text()); // TODO Log
            // display tokens
            for (CoreLabel tok : sent.tokens()) {
                System.out.printf("Word: %s\t%d\t%d%n", tok.word(), tok.beginPosition(), tok.endPosition());
                String word = tok.word();
                if (matcher.test(word)) {
                    tokens.add(word);
                }
            }
        }
        return tokens;
    }

}
