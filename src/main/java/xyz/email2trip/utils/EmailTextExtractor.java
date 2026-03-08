package xyz.email2trip.utils;

import org.jsoup.Jsoup;
import org.simplejavamail.api.email.Email;
import org.simplejavamail.converter.EmailConverter;

import java.nio.file.Path;

public final class EmailTextExtractor {

	private EmailTextExtractor() {
	}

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
			return Jsoup.parse(htmlText).text();
		}
		String plainText = email.getPlainText();
		return plainText == null ? "" : plainText;
	}

}
