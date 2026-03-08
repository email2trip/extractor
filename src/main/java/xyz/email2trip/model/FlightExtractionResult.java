package xyz.email2trip.model;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;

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
		Set<String> flightNumbers = distinctEntityTextsOfType(entityMentions, CustomEntityType.FLIGHT_NUMBER);
		Set<String> airportCodes = distinctEntityTextsOfType(entityMentions, CustomEntityType.AIRPORT_CODE);
		Set<String> airportNames = distinctEntityTextsOfType(entityMentions, CustomEntityType.AIRPORT_NAME);
		Set<String> airlineNames = distinctEntityTextsOfType(entityMentions, CustomEntityType.AIRLINE_NAME);
		Set<String> persons = distinctEntityTextsOfType(entityMentions, CustomEntityType.PERSON);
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
	 * Dentro de cada bloque, usa los dos AIRPORT_CODE distintos vistos en orden como origen y destino.
	 */
	private static List<FlightSegment> inferSegments(List<CoreEntityMention> entityMentions) {
		List<FlightSegment> segments = new ArrayList<>();
		List<String> airportsInCurrentBlock = new ArrayList<>();
		for (CoreEntityMention entityMention : entityMentions) {
			String entityType = entityMention.entityType();
			if (CustomEntityType.AIRPORT_CODE.toString().equals(entityType)) {
				if (!airportsInCurrentBlock.contains(entityMention.text())) {
					airportsInCurrentBlock.add(entityMention.text());
				}
			} else if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityType)) {
				FlightSegment segment = buildSegment(entityMention.text(), airportsInCurrentBlock);
				if (segment != null) {
					segments.add(segment);
				}
				airportsInCurrentBlock = new ArrayList<>();
			}
		}
		return segments;
	}

	/**
	 * Solo genera segmento cuando el bloque previo al vuelo trae exactamente dos aeropuertos distintos.
	 * Si el bloque es ambiguo o incompleto, se descarta para no indicar origen/destino inválido.
	 */
	private static FlightSegment buildSegment(String flightNumber, List<String> airportCodes) {
		if (airportCodes.size() != 2) {
			return null;
		}
		return new FlightSegment(flightNumber, airportCodes.getFirst(), airportCodes.getLast());
	}

	private static Set<String> distinctEntityTextsOfType(List<CoreEntityMention> entityMentions, CustomEntityType entityType) {
		Set<String> entityTexts = new HashSet<>();
		for (CoreEntityMention entityMention : entityMentions) {
			if (entityType.toString().equals(entityMention.entityType())) {
				entityTexts.add(entityMention.text());
			}
		}
		return entityTexts;
	}

	public record FlightSegment(
			String flightNumber,
			String originAirportCode,
			String destinationAirportCode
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
