package xyz.email2trip.api;

import java.util.List;

public record TripRecommendationRequest(
        String city,
        String country,
        int days,
        List<Interest> interests
) {

    public TripRecommendationRequest(String city, String country, int days) {
        this(city, country, days, null);
    }

}
