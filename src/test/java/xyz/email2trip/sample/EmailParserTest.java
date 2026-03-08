package xyz.email2trip.sample;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;

import java.nio.file.Paths;

public class EmailParserTest {

    public static final String EML_FILE = "../dataset/data/raw/flight_001.eml";

    @Test
    void extractTextFromEML() {
        /**
         * Converting between, Email, MimeMessage, EML and Outlook .msg
         * https://www.simplejavamail.org/features.html#section-converting
         */
        Email email = EmailConverter.emlToEmail(Paths.get(EML_FILE).toFile());
        String eml = email.getHTMLText();
        IO.println(eml);
        Assertions.assertNotNull(eml);
        /**
         * Extract attributes, text, and HTML from elements
         * https://jsoup.org/cookbook/extracting-data/attributes-text-html
         */
        Document doc = Jsoup.parse(eml);
        String text = doc.text();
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
