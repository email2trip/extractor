package xyz.email2trip.sample;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.FlightExtractionResult.FlightSegment;
import xyz.email2trip.pipeline.FlightExtractionService;
import xyz.email2trip.pipeline.FlightPipelineResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.ObjectMapper;

public class FlightExtractionTest {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	private static final Path FLIGHT_001_EML = Path.of("../../dataset/data/raw/flight_001.eml");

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
		FlightPipelineResult result = FlightExtractionService.extractFromText(text);
		FlightExtractionResult extraction = result.extraction();
		Assertions.assertEquals("1ABCDE", extraction.pnr());
		Assertions.assertEquals("Martin Miles Young", extraction.passenger());
		Assertions.assertEquals(List.of(new FlightSegment("AC8633", "LGA", "YUL", "2022-07-17", "08:35")), extraction.segments());
		Assertions.assertEquals(Set.of("AC8633"), extraction.raw().flightNumbers());
		Assertions.assertEquals(Set.of("LGA", "YUL"), extraction.raw().airportCodes());
		Assertions.assertEquals(Set.of("Martin Miles Young"), extraction.raw().persons());
	}

	@Test
	void extractBookingFromEML001() {
		FlightPipelineResult result = FlightExtractionService.extractFromEml(FLIGHT_001_EML);
		FlightExtractionResult extraction = result.extraction();
		Assertions.assertEquals("1ABCDE", extraction.pnr());
		Assertions.assertEquals("Martin Miles Young", extraction.passenger());
		Assertions.assertEquals(List.of(new FlightSegment("AC8633", "LGA", "YUL", "2022-07-17", "08:35")), extraction.segments());
		Assertions.assertEquals(Set.of("AC8633"), extraction.raw().flightNumbers());
		Assertions.assertEquals(Set.of("LGA", "YUL"), extraction.raw().airportCodes());
		Assertions.assertEquals(Set.of("Martin Miles Young", "Max"), extraction.raw().persons());
	}

	@Test
	void extractBookingFromEML001AsJson() throws IOException {
		assertJsonExtractionMatches(
				FLIGHT_001_EML,
				Path.of("src/test/resources/expected/flight_001.extraction.json"));
	}

	@Test
	void extractBookingFromEML002AsJson() throws IOException {
		assertJsonExtractionMatches(
				Path.of("../../dataset/data/raw/flight_002.eml"),
				Path.of("src/test/resources/expected/flight_002.extraction.json"));
	}

	@Test
	void extractBookingFromEML003AsJson() throws IOException {
		assertJsonExtractionMatches(
				Path.of("../../dataset/data/raw/flight_003.eml"),
				Path.of("src/test/resources/expected/flight_003.extraction.json"));
	}

	private static void assertJsonExtractionMatches(Path emlPath, Path expectedJsonPath) throws IOException {
		FlightExtractionResult expectedResult = OBJECT_MAPPER.readValue(
				Files.readString(expectedJsonPath),
				FlightExtractionResult.class);
		FlightExtractionResult actualResult = OBJECT_MAPPER.readValue(
				FlightExtractionService.extractFromEmlAsJson(emlPath),
				FlightExtractionResult.class);
		Assertions.assertEquals(expectedResult, actualResult,
				"""
				Flight extraction JSON mismatch.
				Expected:
				%s
				Actual:
				%s
				""".formatted(
						OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(expectedResult),
						OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(actualResult)));
	}

}
