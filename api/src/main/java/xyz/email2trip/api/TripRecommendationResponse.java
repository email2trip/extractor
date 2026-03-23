package xyz.email2trip.api;

import java.util.List;

public record TripRecommendationResponse(
        String city,
        String country,
        int days,
        List<RecommendationDay> itinerary
) {
}
