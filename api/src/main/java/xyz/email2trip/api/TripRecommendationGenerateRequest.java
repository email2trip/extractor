package xyz.email2trip.api;

public record TripRecommendationGenerateRequest(
        String city,
        String country,
        int days
) {
}
