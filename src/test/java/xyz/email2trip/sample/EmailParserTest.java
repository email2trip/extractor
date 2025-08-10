package xyz.email2trip.sample;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;

import java.nio.file.Paths;

/**
 * Converting between, Email, MimeMessage, EML and Outlook .msg
 * https://www.simplejavamail.org/features.html#section-converting
 */
public class EmailParserTest {

    public static final String EML_FILE = "src/main/resources/mail/flight_001.eml";

    @Test
    void extractTextFromEML() {
        Email email = EmailConverter.emlToEmail(Paths.get(EML_FILE).toFile());
        String eml = email.getHTMLText();
        Assertions.assertNotNull(eml);
        Document doc = Jsoup.parse(eml);
        String text = doc.text();
        System.out.println(text);
        Assertions.assertTrue(text.contains("Booking Reference: ABC123"));
        Assertions.assertTrue(text.contains("Passengers John Doe"));
        Assertions.assertTrue(text.contains("Ticket number 1234567890123"));
        Assertions.assertTrue(text.contains("Sunday 17 Jul, 2022 08:30"));
        Assertions.assertTrue(text.contains("New York LaGuardia (LGA)"));
        Assertions.assertTrue(text.contains("Montréal Montréal-Trudeau Int. (YUL)"));
    }

}
