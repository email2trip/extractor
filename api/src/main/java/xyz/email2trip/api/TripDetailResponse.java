package xyz.email2trip.api;

import java.util.List;

public record TripDetailResponse(
        Long id,
        String name,
        String startDate,
        String endDate,
        String finalDestinationCity,
        String finalDestinationCountry,
        ExtractionResponse extraction,
        List<TripRecommendationResponse> savedRecommendations
) {
}
