package xyz.email2trip.api;

public record TripRecommendationRequest(
        String city,
        String country,
        int days
) {
}
