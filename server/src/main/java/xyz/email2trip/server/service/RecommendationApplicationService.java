package xyz.email2trip.server.service;

import org.springframework.stereotype.Service;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.recommender.service.TripRecommendationService;

@Service
public class RecommendationApplicationService {

    private final TripRecommendationService tripRecommendationService;

    public RecommendationApplicationService(TripRecommendationService tripRecommendationService) {
        this.tripRecommendationService = tripRecommendationService;
    }

    public TripRecommendationResponse recommend(TripRecommendationRequest request) {
        return tripRecommendationService.recommend(request);
    }

}
