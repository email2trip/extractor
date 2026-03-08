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
		List<String> airportCodes
) {
	public static FlightExtractionResult from(CoreDocument doc) {
		Set<String> pnrCodes = new LinkedHashSet<>();
		Set<String> flightNumbers = new LinkedHashSet<>();
		Set<String> airportCodes = new LinkedHashSet<>();
		for (CoreEntityMention entityMention : doc.entityMentions()) {
			String entityType = entityMention.entityType();
			if (CustomEntityType.PNR_CODE.toString().equals(entityType)) {
				pnrCodes.add(entityMention.text());
			} else if (CustomEntityType.FLIGHT_NUMBER.toString().equals(entityType)) {
				flightNumbers.add(entityMention.text());
			} else if (CustomEntityType.AIRPORT_CODE.toString().equals(entityType)) {
				airportCodes.add(entityMention.text());
			}
		}
		return new FlightExtractionResult(
				new ArrayList<>(pnrCodes),
				new ArrayList<>(flightNumbers),
				new ArrayList<>(airportCodes));
	}

}
