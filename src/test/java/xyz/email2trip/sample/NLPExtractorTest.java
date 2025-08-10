package xyz.email2trip.sample;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.util.CoreMap;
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
import java.util.regex.Pattern;

public class NLPExtractorTest {

    // https://amadeus.com/en/travel-glossary/passenger-name-record
    // https://en.wikipedia.org/wiki/Passenger_name_record
    private static final Pattern PNR_PATTERN = Pattern.compile("^[A-Z0-9]{6}$");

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
     * An example of performing tokenization with Stanford CoreNLP
     * https://www.baeldung.com/java-nlp-libraries
     */
    @Test
    void givenSampleText_whenTokenize_thenExpectedTokensReturned() {
        String text = "The german shepard display an act of kindness";
        List<String> tokens = getMatchedElements(text, _ -> true);
        Assertions.assertEquals("The german shepard display an act of kindness", String.join(" ", tokens));
    }

    static List<String> getMatchedElements(String text, Predicate<String> matcher) {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit");
        props.setProperty("tokenize.language", "en");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        Annotation document = new Annotation(text);
        pipeline.annotate(document);
        List<CoreMap> sentences = document.get(CoreAnnotations.SentencesAnnotation.class);
        List<String> tokens = new ArrayList<>();
        for (CoreMap sentence : sentences) {
            for (CoreLabel token : sentence.get(CoreAnnotations.TokensAnnotation.class)) {
                String word = token.get(CoreAnnotations.TextAnnotation.class);
                if (matcher.test(word)) {
                    tokens.add(word);
                }
            }
        }
        return tokens;
    }

}
