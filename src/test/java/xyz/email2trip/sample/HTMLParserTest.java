package xyz.email2trip.sample;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Extract attributes, text, and HTML from elements
 * https://jsoup.org/cookbook/extracting-data/attributes-text-html
 */
public class HTMLParserTest {

    @Test
    void extractTextFromHTML() {
        String html = """
                <html>
                 <head>
                  <title>First parse</title>
                 </head>
                 <body>
                  <p>Parsed HTML into a doc.</p>
                 </body>
                </html>
                """;
        Document doc = Jsoup.parse(html);
        Assertions.assertEquals("First parse Parsed HTML into a doc.", doc.text());
    }

}
