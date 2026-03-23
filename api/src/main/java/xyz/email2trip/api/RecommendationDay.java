package xyz.email2trip.api;

import java.util.List;

public record RecommendationDay(
        int day,
        String title,
        String summary,
        List<RecommendationPlace> places
) {
}
