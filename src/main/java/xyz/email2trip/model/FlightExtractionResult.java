package xyz.email2trip.model;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record FlightExtractionResult(
		List<String> pnrCodes,
		List<String> flightNumbers,
		List<String> airportCodes,
		String originAirportCode,
		String destinationAirportCode
) {

	public static FlightExtractionResult from(CoreDocument doc) {
		Set<String> pnrCodes = new LinkedHashSet<>();
		Set<String> flightNumbers = new LinkedHashSet<>();
		Set<String> airportCodes = new LinkedHashSet<>();
		List<CoreEntityMention> entityMentions = doc.entityMentions();
		for (CoreEntityMention entityMention : entityMentions) {
			String entityType = entityMention.entityType();
			if (CustomEntityType.PNR_CODE.toString().equals(entityType)) {
				pnrCodes.add(entityMention.text());
			} else if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityType)) {
				flightNumbers.add(entityMention.text());
			} else if (CustomEntityType.AIRPORT_CODE.toString().equals(entityType)) {
				airportCodes.add(entityMention.text());
			}
		}
		AirportRoute route = inferSingleSegmentRoute(entityMentions);
		return new FlightExtractionResult(
				new ArrayList<>(pnrCodes),
				new ArrayList<>(flightNumbers),
				new ArrayList<>(airportCodes),
				route.originAirportCode(),
				route.destinationAirportCode());
	}

	/**
	 * si hay exactamente un FLIGHT_NUMBER
	 * y exactamente dos AIRPORT_CODE distintos en orden de aparición
	 * entonces originAirportCode = primero y destinationAirportCode = segundo
	 * en cualquier otro caso, ambos quedan null
	 */
	private static AirportRoute inferSingleSegmentRoute(List<CoreEntityMention> entityMentions) {
		List<String> flightNumbers = distinctEntityTextsOfType(entityMentions, CustomEntityType.FLIGHT_NUMBER);
		if (flightNumbers.size() != 1) {
			return AirportRoute.empty();
		}
		List<String> airportCodes = distinctEntityTextsOfType(entityMentions, CustomEntityType.AIRPORT_CODE);
		if (airportCodes.size() != 2) {
			return AirportRoute.empty();
		}
		return new AirportRoute(airportCodes.getFirst(), airportCodes.get(1));
	}

	private static List<String> distinctEntityTextsOfType(List<CoreEntityMention> entityMentions, CustomEntityType entityType) {
		Set<String> entityTexts = new LinkedHashSet<>();
		for (CoreEntityMention entityMention : entityMentions) {
			if (entityType.toString().equals(entityMention.entityType())) {
				entityTexts.add(entityMention.text());
			}
		}
		return new ArrayList<>(entityTexts);
	}

	private record AirportRoute(String originAirportCode, String destinationAirportCode) {

		private static AirportRoute empty() {
			return new AirportRoute(null, null);
		}

	}

}
