package xyz.email2trip.model;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.time.TimeAnnotations;
import edu.stanford.nlp.time.Timex;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public record FlightExtractionResult(
		String pnr,
		String passenger,
		List<FlightSegment> segments,
		RawFlightExtraction raw
) {

	private static final DateTimeFormatter COMPACT_DATE_FORMATTER =
			new DateTimeFormatterBuilder()
					.parseCaseInsensitive()
					.appendPattern("ddMMMyy")
					.toFormatter(Locale.ENGLISH);

	public static FlightExtractionResult from(CoreDocument doc) {
		List<CoreEntityMention> entityMentions = doc.entityMentions();
		// Datos RAW donde se indica en sets lo identificado
		Set<String> flightNumbers = distinctEntityTextSetOfType(entityMentions, CustomEntityType.FLIGHT_NUMBER);
		Set<String> airportCodes = distinctEntityTextSetOfType(entityMentions, CustomEntityType.AIRPORT_CODE);
		Set<String> airportNames = distinctEntityTextSetOfType(entityMentions, CustomEntityType.AIRPORT_NAME);
		Set<String> airlineNames = distinctEntityTextSetOfType(entityMentions, CustomEntityType.AIRLINE_NAME);
		Set<String> persons = distinctEntityTextSetOfType(entityMentions, CustomEntityType.PERSON);
		// Datos concretos y relevantes
		// Por ahora el primer PNR_CODE que aparece. Podría ser elegir la de mayor confidence
		String pnr = inferPnr(entityMentions);
		// Por ahora la primera PERSON que aparece. Podrían ser más o elegir de la mayor confidence
		String passenger = inferPassenger(doc);
		// Los segmentos, donde cada segmento es un código de vuelo, un aeropuerto de origen y uno de destino
		List<FlightSegment> segments = inferSegments(entityMentions);
		return new FlightExtractionResult(
				pnr,
				passenger,
				segments,
				new RawFlightExtraction(flightNumbers, airportCodes, airportNames, airlineNames, persons));
	}

	/**
	 * Encuentra el PERSON con mayor confidence. Por ahora un solo nombre.
	 */
	public static String inferPassenger(List<CoreEntityMention> entityMentions) {
		CoreEntityMention personEntity = null;
		for (CoreEntityMention entityMention : entityMentions) {
			if (entityMention.entityType().equals("PERSON")) {
				if (personEntity == null || isBetterPassengerCandidate(entityMention, personEntity)) {
					personEntity = entityMention;
				}
			}
		}
		return personEntity == null ? null : normalizePassenger(personEntity.text());
	}

	// NLP toma a "Max" de la sección de equipaje como PERSON con mayor confidence que un nombre real
	// Preferimos nombres con 2 o 3 palabras por sobre los de 1 palabra como Max.
	private static boolean isBetterPassengerCandidate(CoreEntityMention candidate, CoreEntityMention currentBest) {
		int candidateWordCount = wordCount(candidate.text());
		int currentBestWordCount = wordCount(currentBest.text());
		boolean candidateLooksLikeFullName = candidateWordCount >= 2;
		boolean currentBestLooksLikeFullName = currentBestWordCount >= 2;
		if (candidateLooksLikeFullName != currentBestLooksLikeFullName) {
			return candidateLooksLikeFullName;
		}
		Double candidateConfidence = candidate.entityTypeConfidences().get("PERSON");
		Double currentBestConfidence = currentBest.entityTypeConfidences().get("PERSON");
		if (candidateConfidence != null && currentBestConfidence != null && !candidateConfidence.equals(currentBestConfidence)) {
			return candidateConfidence > currentBestConfidence;
		}
		return candidateWordCount > currentBestWordCount;
	}

	private static int wordCount(String value) {
		if (value == null || value.isBlank()) {
			return 0;
		}
		return value.trim().split("\\s+").length;
	}

	public static String inferPassenger(CoreDocument doc) {
		return inferPassenger(doc.entityMentions());
	}

	private static String inferPnr(List<CoreEntityMention> entityMentions) {
		for (CoreEntityMention entityMention : entityMentions) {
			if (CustomEntityType.PNR_CODE.toString().equals(entityMention.entityType())) {
				return entityMention.text();
			}
		}
		return null;
	}

	/**
	 * Intenta primero el patrón clásico donde aeropuertos/horas vienen antes del vuelo.
	 * LGA 08:35 YUL 09:59 AC8633
	 * Sino prueba un layout de boarding pass donde el vuelo aparece antes de aeropuertos y horas.
	 * 22SEP25 OS208 FRA 12:50 VIE 14:15
	 */
	private static List<FlightSegment> inferSegments(List<CoreEntityMention> entityMentions) {
		List<FlightSegment> segments = new ArrayList<>();
		List<Integer> flightMentionIndexes = new ArrayList<>();
		for (int index = 0; index < entityMentions.size(); index++) {
			if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityMentions.get(index).entityType())) {
				flightMentionIndexes.add(index);
			}
		}
		for (int flightIndexPosition = 0; flightIndexPosition < flightMentionIndexes.size(); flightIndexPosition++) {
			int flightMentionIndex = flightMentionIndexes.get(flightIndexPosition);
			int previousFlightMentionIndex = flightIndexPosition == 0 ? -1 : flightMentionIndexes.get(flightIndexPosition - 1);
			int nextFlightMentionIndex = flightIndexPosition == flightMentionIndexes.size() - 1
					? entityMentions.size()
					: flightMentionIndexes.get(flightIndexPosition + 1);
			String flightNumber = entityMentions.get(flightMentionIndex).text();
			List<CoreEntityMention> mentionsBeforeFlight = nonFlightMentions(entityMentions, previousFlightMentionIndex + 1, flightMentionIndex);
			List<CoreEntityMention> mentionsUpToFlight = nonFlightMentions(entityMentions, 0, flightMentionIndex);
			FlightSegment segment = buildSegment(flightNumber, mentionsBeforeFlight, mentionsUpToFlight, true);
			if (segment == null) {
				List<CoreEntityMention> mentionsAfterFlight = nonFlightMentions(entityMentions, flightMentionIndex + 1, nextFlightMentionIndex);
				segment = buildSegment(flightNumber, mentionsAfterFlight, joinMentions(mentionsUpToFlight, mentionsAfterFlight), false);
			}
			if (segment != null) {
				addOrReplaceSegmentByFlightNumber(segments, segment);
			}
		}
		segments.sort(Comparator
				.comparing(FlightSegment::departureDate, Comparator.nullsLast(String::compareTo))
				.thenComparing(FlightSegment::departureTime, Comparator.nullsLast(String::compareTo))
				.thenComparing(FlightSegment::flightNumber));
		return segments;
	}

	/**
	 * Evita conservar dos segmentos para el mismo vuelo cuando el mail repite el número en resúmenes o baggage.
	 */
	private static void addOrReplaceSegmentByFlightNumber(List<FlightSegment> segments, FlightSegment candidateSegment) {
		for (int index = 0; index < segments.size(); index++) {
			FlightSegment existingSegment = segments.get(index);
			if (existingSegment.flightNumber().equals(candidateSegment.flightNumber())) {
				segments.set(index, candidateSegment);
				return;
			}
		}
		segments.add(candidateSegment);
	}

	/**
	 * Usa un bloque para resolver aeropuertos y hora, y otro para fecha cuando el layout separa vuelo y aeropuertos.
	 */
	private static FlightSegment buildSegment(
			String flightNumber,
			List<CoreEntityMention> airportAndTimeMentions,
			List<CoreEntityMention> dateMentions,
			boolean searchFromEnd
	) {
		List<String> airportCodes = nearestEntityTextsOfType(airportAndTimeMentions, CustomEntityType.AIRPORT_CODE, searchFromEnd, 2);
		if (airportCodes.size() != 2) {
			return null;
		}
		return new FlightSegment(
				flightNumber,
				airportCodes.getFirst(),
				airportCodes.getLast(),
				inferDepartureDate(dateMentions),
				inferDepartureTime(airportAndTimeMentions, searchFromEnd));
	}

	/**
	 * Recorta una ventana sin el FLIGHT_NUMBER para poder reutilizar la misma lógica en layouts distintos.
	 */
	private static List<CoreEntityMention> nonFlightMentions(List<CoreEntityMention> entityMentions, int startInclusive, int endExclusive) {
		List<CoreEntityMention> blockMentions = new ArrayList<>();
		for (int index = startInclusive; index < endExclusive; index++) {
			CoreEntityMention entityMention = entityMentions.get(index);
			if (!CustomEntityType.FLIGHT_NUMBER.toString().equals(entityMention.entityType())) {
				blockMentions.add(entityMention);
			}
		}
		return blockMentions;
	}

	private static List<CoreEntityMention> joinMentions(List<CoreEntityMention> leftMentions, List<CoreEntityMention> rightMentions) {
		List<CoreEntityMention> joinedMentions = new ArrayList<>(leftMentions);
		joinedMentions.addAll(rightMentions);
		return joinedMentions;
	}

	/**
	 * Devuelve los textos distintos de un tipo en orden de aparicion para usarlos en la inferencia del tramo.
	 */
	private static List<String> distinctEntityTextsOfType(List<CoreEntityMention> entityMentions, CustomEntityType entityType) {
		List<String> entityTexts = new ArrayList<>();
		for (CoreEntityMention entityMention : entityMentions) {
			if (entityType.toString().equals(entityMention.entityType()) && !entityTexts.contains(entityMention.text())) {
				entityTexts.add(entityMention.text());
			}
		}
		return entityTexts;
	}

	private static Set<String> distinctEntityTextSetOfType(List<CoreEntityMention> entityMentions, CustomEntityType entityType) {
		return new HashSet<>(distinctEntityTextsOfType(entityMentions, entityType));
	}

	/**
	 * Toma las entidades más cercanas al vuelo dentro del bloque para evitar mezclar tramos previos en el mismo mail.
	 */
	private static List<String> nearestEntityTextsOfType(
			List<CoreEntityMention> entityMentions,
			CustomEntityType entityType,
			boolean searchFromEnd,
			int limit
	) {
		List<String> entityTexts = new ArrayList<>();
		if (searchFromEnd) {
			for (int index = entityMentions.size() - 1; index >= 0 && entityTexts.size() < limit; index--) {
				CoreEntityMention entityMention = entityMentions.get(index);
				if (entityType.toString().equals(entityMention.entityType()) && !entityTexts.contains(entityMention.text())) {
					entityTexts.addFirst(entityMention.text());
				}
			}
			return entityTexts;
		}
		for (CoreEntityMention entityMention : entityMentions) {
			if (entityType.toString().equals(entityMention.entityType()) && !entityTexts.contains(entityMention.text())) {
				entityTexts.add(entityMention.text());
				if (entityTexts.size() == limit) {
					return entityTexts;
				}
			}
		}
		return entityTexts;
	}

	/**
	 * Usa la última fecha del bloque para evitar tomar la "Date of issue" cuando ya apareció la fecha del vuelo.
	 */
	private static String inferDepartureDate(List<CoreEntityMention> blockMentions) {
		String departureDate = null;
		for (CoreEntityMention entityMention : blockMentions) {
			if (CustomEntityType.DATE.toString().equals(entityMention.entityType())) {
				String normalizedDate = normalizeDate(entityMention);
				if (normalizedDate != null) {
					departureDate = normalizedDate;
				}
			}
		}
		return departureDate;
	}

	/**
	 * Usa la primera hora del bloque, que en estos mails coincide con la hora de salida del tramo.
	 */
	private static String inferDepartureTime(List<CoreEntityMention> blockMentions, boolean searchFromEnd) {
		List<String> times = new ArrayList<>();
		if (searchFromEnd) {
			for (int index = blockMentions.size() - 1; index >= 0 && times.size() < 2; index--) {
				CoreEntityMention entityMention = blockMentions.get(index);
				if (CustomEntityType.TIME.toString().equals(entityMention.entityType())) {
					String normalizedTime = normalizeTime(entityMention);
					if (normalizedTime != null && !times.contains(normalizedTime)) {
						times.addFirst(normalizedTime);
					}
				}
			}
		} else {
			for (CoreEntityMention entityMention : blockMentions) {
				if (CustomEntityType.TIME.toString().equals(entityMention.entityType())) {
					String normalizedTime = normalizeTime(entityMention);
					if (normalizedTime != null && !times.contains(normalizedTime)) {
						times.add(normalizedTime);
						if (times.size() == 2) {
							break;
						}
					}
				}
			}
		}
		return times.isEmpty() ? null : times.getFirst();
	}

	private static String normalizeDate(CoreEntityMention entityMention) {
		if (!entityMention.text().matches(".*\\d.*")) {
			return null;
		}
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		if (timex != null && timex.value() != null && !timex.value().isBlank()) {
			String normalizedDate = timex.value().replaceFirst("T.*$", "");
			return normalizedDate.matches("\\d{4}-\\d{2}-\\d{2}") ? normalizedDate : null;
		}
		return normalizeCompactDate(entityMention.text());
	}

	private static String normalizeTime(CoreEntityMention entityMention) {
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		if (timex != null && timex.value() != null && !timex.value().isBlank()) {
			String normalizedTime = timex.value().replaceFirst("^.*T", "");
			if (normalizedTime.matches("\\d{2}:\\d{2}(:\\d{2})?")) {
				return normalizedTime.substring(0, 5);
			}
		}
		String rawTime = entityMention.text();
		return rawTime.matches(".*\\d.*") ? rawTime : null;
	}

	private static String toTitleCase(String word) {
		return word.substring(0, 1) + word.substring(1).toLowerCase();
	}

	private static String normalizePassenger(String rawPassenger) {
		if (rawPassenger == null) {
			return null;
		}
		if (!rawPassenger.matches("[A-Z][A-Z'\\-]*, [A-Z][A-Z'\\-]*(?: [A-Z][A-Z'\\-]*)* (MR|MRS|MS|MISS|DR)")) {
			return rawPassenger;
		}
		String[] passengerParts = rawPassenger.split(", ", 2);
		String surname = passengerParts[0];
		String[] trailingParts = passengerParts[1].split(" ");
		List<String> givenNames = new ArrayList<>();
		for (int index = 0; index < trailingParts.length - 1; index++) {
			givenNames.add(toTitleCase(trailingParts[index]));
		}
		return toTitleCase(surname) + " " + String.join(" ", givenNames);
	}

	private static String normalizeCompactDate(String rawDate) {
		if (rawDate == null || !rawDate.matches("\\d{2}[A-Z]{3}\\d{2}")) {
			return null;
		}
		try {
			return LocalDate.parse(rawDate, COMPACT_DATE_FORMATTER).toString();
		} catch (DateTimeParseException ignored) {
			return null;
		}
	}

	public record FlightSegment(
			String flightNumber,
			String departureAirport,
			String arrivalAirport,
			String departureDate,
			String departureTime
	) {
	}

	public record RawFlightExtraction(
			Set<String> flightNumbers,
			Set<String> airportCodes,
			Set<String> airportNames,
			Set<String> airlineNames,
			Set<String> persons
	) {
	}

}
