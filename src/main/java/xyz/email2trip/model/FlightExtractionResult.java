package xyz.email2trip.model;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.time.TimeAnnotations;
import edu.stanford.nlp.time.Timex;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record FlightExtractionResult(
		String pnr,
		String passenger,
		List<FlightSegment> segments,
		RawFlightExtraction raw
) {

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
		String passenger = inferPassenger(entityMentions);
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
				if (personEntity == null ||
						(entityMention.entityTypeConfidences().get("PERSON") != null
								&& entityMention.entityTypeConfidences().get("PERSON") > personEntity.entityTypeConfidences().get("PERSON"))) {
					personEntity = entityMention;
				}
			}
		}
		return personEntity == null ? null : personEntity.text();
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
	 * Recorre las entidades en orden y define un segmento cada vez que encuentra un FLIGHT_NUMBER.
	 * Dentro de cada bloque, usa los dos AIRPORT_CODE distintos vistos en orden y toma DATE/TIME del tramo.
	 */
	private static List<FlightSegment> inferSegments(List<CoreEntityMention> entityMentions) {
		List<FlightSegment> segments = new ArrayList<>();
		List<CoreEntityMention> currentBlockMentions = new ArrayList<>();
		for (CoreEntityMention entityMention : entityMentions) {
			if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityMention.entityType())) {
				FlightSegment segment = buildSegment(entityMention.text(), currentBlockMentions);
				if (segment != null) {
					segments.add(segment);
				}
				currentBlockMentions = new ArrayList<>();
			} else {
				currentBlockMentions.add(entityMention);
			}
		}
		return segments;
	}

	/**
	 * Solo genera segmento cuando el bloque previo al vuelo trae exactamente dos aeropuertos distintos.
	 * La fecha sale del ultimo DATE del bloque y la hora de salida del primer TIME del tramo.
	 */
	private static FlightSegment buildSegment(String flightNumber, List<CoreEntityMention> blockMentions) {
		List<String> airportCodes = distinctEntityTextsOfType(blockMentions, CustomEntityType.AIRPORT_CODE);
		if (airportCodes.size() != 2) {
			return null;
		}
		return new FlightSegment(
				flightNumber,
				airportCodes.getFirst(),
				airportCodes.getLast(),
				inferDepartureDate(blockMentions),
				inferDepartureTime(blockMentions));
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
	private static String inferDepartureTime(List<CoreEntityMention> blockMentions) {
		for (CoreEntityMention entityMention : blockMentions) {
			if (CustomEntityType.TIME.toString().equals(entityMention.entityType())) {
				String normalizedTime = normalizeTime(entityMention);
				if (normalizedTime != null) {
					return normalizedTime;
				}
			}
		}
		return null;
	}

	private static String normalizeDate(CoreEntityMention entityMention) {
		if (!entityMention.text().matches(".*\\d.*")) {
			return null;
		}
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		if (timex == null || timex.value() == null || timex.value().isBlank()) {
			return null;
		}
		String normalizedDate = timex.value().replaceFirst("T.*$", "");
		return normalizedDate.matches("\\d{4}-\\d{2}-\\d{2}") ? normalizedDate : null;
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
