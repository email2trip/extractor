package xyz.email2trip.server.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.server.security.UserProfileService;
import xyz.email2trip.server.service.RecommendationApplicationService;

import java.security.Principal;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationApplicationService recommendationApplicationService;
    private final UserProfileService userProfileService;

    public RecommendationController(
            RecommendationApplicationService recommendationApplicationService,
            UserProfileService userProfileService
    ) {
        this.recommendationApplicationService = recommendationApplicationService;
        this.userProfileService = userProfileService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripRecommendationResponse recommend(@RequestBody TripRecommendationRequest request, Principal principal) {
        TripRecommendationRequest enrichedRequest = new TripRecommendationRequest(
                request.city(),
                request.country(),
                request.days(),
                userProfileService.findInterests(principal.getName()).stream().sorted().toList()
        );
        return recommendationApplicationService.recommend(enrichedRequest);
    }

    @PostMapping(path = "/geocode", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripRecommendationResponse geocode(@RequestBody TripRecommendationResponse recommendation) {
        return recommendationApplicationService.enrichWithCoordinates(recommendation);
    }

}
