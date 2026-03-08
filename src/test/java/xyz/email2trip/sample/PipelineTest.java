package xyz.email2trip.sample;

import edu.stanford.nlp.ling.CoreLabel;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.pipeline.CoreSentence;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import xyz.email2trip.model.CustomEntityType;
import xyz.email2trip.pipeline.FlightPipeline;
import xyz.email2trip.utils.EmailTextExtractor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class PipelineTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Path FLIGHT_001_EML = Path.of(EmailParserTest.EML_FILE);
    private static final Path FLIGHT_002_EML = Path.of("../dataset/data/raw/flight_002.eml");

    /**
     * An example of performing tokenization with Stanford CoreNLP
     * https://www.baeldung.com/java-nlp-libraries
     */
    @Test
    void givenSampleText_whenTokenize_thenExpectedTokensReturned() {
        String text = "The german shepard display an act of kindness";
        List<String> tokens = getTokenTexts(FlightPipeline.annotateText(text));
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
        CoreDocument doc = FlightPipeline.annotateText(text);
        Assertions.assertLinesMatch(List.of("1ABCDE"), getEntityTexts(doc, CustomEntityType.PNR_CODE));
        Assertions.assertEquals(Set.of("LGA", "YUL"), Set.copyOf(getEntityTexts(doc, CustomEntityType.AIRPORT_CODE)));
        Assertions.assertLinesMatch(List.of("AC8633"), getEntityTexts(doc, CustomEntityType.FLIGHT_NUMBER));
    }

    @Test
    void extractBookingFromEML001() {
        String text = EmailTextExtractor.extractVisibleText(FLIGHT_001_EML);
        CoreDocument doc = FlightPipeline.annotateText(text);
        Assertions.assertLinesMatch(List.of("1ABCDE"), getEntityTexts(doc, CustomEntityType.PNR_CODE));
        Assertions.assertEquals(Set.of("LGA", "YUL"), Set.copyOf(getEntityTexts(doc, CustomEntityType.AIRPORT_CODE)));
        Assertions.assertLinesMatch(List.of("AC8633"), getEntityTexts(doc, CustomEntityType.FLIGHT_NUMBER));
    }

    @Test
    void extractBookingFromEML001AsJson() throws IOException {
        String text = EmailTextExtractor.extractVisibleText(FLIGHT_001_EML);
        JsonNode expectedJson = OBJECT_MAPPER.readTree(Files.readString(Path.of("src/test/resources/expected/flight_001.extraction.json")));
        JsonNode actualJson = OBJECT_MAPPER.readTree(FlightPipeline.extractResultAsJson(text));
        Assertions.assertEquals(expectedJson, actualJson,
                """
                Flight extraction JSON mismatch.
                Expected:
                %s
                Actual:
                %s
                """.formatted(
                        OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(expectedJson),
                        OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(actualJson)));
    }

    @Test
    void extractBookingFromEML002AsJson() throws IOException {
        String text = EmailTextExtractor.extractVisibleText(FLIGHT_002_EML);
        JsonNode expectedJson = OBJECT_MAPPER.readTree(Files.readString(Path.of("src/test/resources/expected/flight_002.extraction.json")));
        JsonNode actualJson = OBJECT_MAPPER.readTree(FlightPipeline.extractResultAsJson(text));
        Assertions.assertEquals(expectedJson, actualJson,
                """
                Flight extraction JSON mismatch.
                Expected:
                %s
                Actual:
                %s
                """.formatted(
                        OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(expectedJson),
                        OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(actualJson)));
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
