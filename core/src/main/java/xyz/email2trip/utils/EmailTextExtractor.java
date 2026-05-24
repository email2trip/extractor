package xyz.email2trip.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;

import java.nio.file.Path;

public class EmailTextExtractor {

	public static String extractVisibleText(Path emlPath) {
		/**
		 * Converting between, Email, MimeMessage, EML and Outlook .msg
		 * https://www.simplejavamail.org/features.html#section-converting
		 */
		Email email = EmailConverter.emlToEmail(emlPath.toFile());
		String htmlText = email.getHTMLText();
		if (htmlText != null && !htmlText.isBlank()) {
			/**
			 * Extract attributes, text, and HTML from elements
			 * https://jsoup.org/cookbook/extracting-data/attributes-text-html
			 */
			Document document = Jsoup.parse(htmlText);
			// Descartamos los footers de los mails.
			removeKnownFooters(document);
			return document.text();
		}
		String plainText = email.getPlainText();
		return plainText == null ? "" : plainText;
	}

	private static void removeKnownFooters(Document document) {
		document.select("#footer, .footer, .footerCell, .footerMetaCellMM, .footerResize, "
				+ ".footer-bg, .mso-footer-bg, .footer-text, .mso-footer-text, .imprint").remove();
	}

}
