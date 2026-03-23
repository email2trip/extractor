package xyz.email2trip.server.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.server.service.RecommendationApplicationService;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationApplicationService recommendationApplicationService;

    public RecommendationController(RecommendationApplicationService recommendationApplicationService) {
        this.recommendationApplicationService = recommendationApplicationService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripRecommendationResponse recommend(@RequestBody TripRecommendationRequest request) {
        return recommendationApplicationService.recommend(request);
    }

}
