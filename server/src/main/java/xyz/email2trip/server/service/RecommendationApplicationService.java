package xyz.email2trip.server.service;

import org.springframework.stereotype.Service;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.recommender.service.TripRecommendationService;

@Service
public class RecommendationApplicationService {

    private final TripRecommendationService tripRecommendationService;
    private final PoiGeocodingService poiGeocodingService;

    public RecommendationApplicationService(
            TripRecommendationService tripRecommendationService,
            PoiGeocodingService poiGeocodingService
    ) {
        this.tripRecommendationService = tripRecommendationService;
        this.poiGeocodingService = poiGeocodingService;
    }

    public TripRecommendationResponse recommend(TripRecommendationRequest request) {
        return tripRecommendationService.recommend(request);
    }

    public TripRecommendationResponse enrichWithCoordinates(TripRecommendationResponse recommendation) {
        return poiGeocodingService.enrich(recommendation);
    }

}
