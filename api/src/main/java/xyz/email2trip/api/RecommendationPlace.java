package xyz.email2trip.api;

public record RecommendationPlace(
        String name,
        String description,
        String category,
        Double latitude,
        Double longitude
) {

    public RecommendationPlace(String name, String description, String category) {
        this(name, description, category, null, null);
    }

}
