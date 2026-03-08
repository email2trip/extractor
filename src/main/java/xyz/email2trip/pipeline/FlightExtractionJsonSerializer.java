package xyz.email2trip.pipeline;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import xyz.email2trip.model.FlightExtractionResult;

public final class FlightExtractionJsonSerializer {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	private FlightExtractionJsonSerializer() {
	}

	public static String toJson(FlightExtractionResult result) {
		try {
			return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(result);
		} catch (JacksonException exception) {
			throw new IllegalStateException("Failed to serialize flight extraction result", exception);
		}
	}

}
