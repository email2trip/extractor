package xyz.email2trip.model;

public enum CustomEntityType {

	AIRPORT_CODE("🛄"),
	FLIGHT_NUMBER("✈️"),
	PNR_CODE("🎫"),
	PERSON("😃"),
	DATE("📅");

	private final String display;

	CustomEntityType(String display) {
		this.display = display;
	}

	public String getDisplay() {
		return display;
	}

}
