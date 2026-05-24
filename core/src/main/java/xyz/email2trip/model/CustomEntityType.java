package xyz.email2trip.model;

public enum CustomEntityType {

	AIRPORT_CODE("🛄"),
	FLIGHT_NUMBER("✈️"),
	PNR_CODE("🎫"),
	TRAIN_TICKET_CODE("🎫"),
	PERSON("😃"),
	DATE("📅"),
	TIME("🕒"),
	FLIGHT_SEGMENT_MARKER(""),
	AIRPORT_NAME("✅"), // Por ahora las identificamos para que no sean falsos positivos de PERSON
	AIRLINE_NAME("✅"),
	TRAIN_STATION("🚉"),
	TRAIN_NUMBER("🚆"),
	TRAIN_CONNECTION("🔗");

	private final String display;

	CustomEntityType(String display) {
		this.display = display;
	}

	public String getDisplay() {
		return display;
	}

}
