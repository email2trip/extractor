package xyz.email2trip.sample;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import xyz.email2trip.utils.EmailTextExtractor;

import java.nio.file.Paths;

public class EmailTextExtractorTest {

    public static final String EML_FILE = "../dataset/data/raw/flight_001.eml";

    @Test
    void extractTextFromEML() {
        String text = EmailTextExtractor.extractVisibleText(Paths.get(EML_FILE));
        IO.println(text);
        Assertions.assertTrue(text.contains("Booking reference 1ABCDE"));
        Assertions.assertTrue(text.contains("Passengers Martin Miles Young"));
        Assertions.assertTrue(text.contains("Ticket no.: 1234567890123"));
        Assertions.assertTrue(text.contains("Sun 17 Jul, 2022"));
        Assertions.assertTrue(text.contains("New York LGA 08:35"));
        Assertions.assertTrue(text.contains("Montréal YUL 09:59"));
        Assertions.assertFalse(text.contains("<html>"));
    }

}
