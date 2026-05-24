package xyz.email2trip.server.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import xyz.email2trip.api.TripCreationResponse;
import xyz.email2trip.api.TripDetailResponse;
import xyz.email2trip.api.TripRecommendationGenerateRequest;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.api.TripRenameRequest;
import xyz.email2trip.server.service.TripApplicationService;

import java.io.IOException;
import java.security.Principal;

@RestController
@RequestMapping("/api/trips")
public class TripApiController {

    private final TripApplicationService tripApplicationService;

    public TripApiController(TripApplicationService tripApplicationService) {
        this.tripApplicationService = tripApplicationService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripCreationResponse createTrip(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "type", defaultValue = "flight") String type,
            Principal principal
    ) throws IOException {
        return tripApplicationService.createTrip(principal.getName(), file, type);
    }

    @GetMapping(path = "/{tripId}",
            produces = MediaType.APPLICATION_JSON_VALUE)
    public TripDetailResponse getTrip(@PathVariable Long tripId, Principal principal) {
        return tripApplicationService.findTripDetail(principal.getName(), tripId)
                .orElseThrow(() -> new IllegalArgumentException("Trip not found."));
    }

    @PutMapping(path = "/{tripId}/name",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripDetailResponse renameTrip(
            @PathVariable Long tripId,
            @RequestBody TripRenameRequest request,
            Principal principal
    ) {
        return tripApplicationService.renameTrip(principal.getName(), tripId, request.name());
    }

    @DeleteMapping(path = "/{tripId}")
    public void deleteTrip(@PathVariable Long tripId, Principal principal) {
        tripApplicationService.deleteTrip(principal.getName(), tripId);
    }

    @PostMapping(path = "/{tripId}/recommendations/generate",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripRecommendationResponse generateRecommendation(
            @PathVariable Long tripId,
            @RequestBody TripRecommendationGenerateRequest request,
            Principal principal
    ) {
        return tripApplicationService.generateRecommendation(principal.getName(), tripId, request);
    }

    @PutMapping(path = "/{tripId}/recommendations",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TripRecommendationResponse saveRecommendation(
            @PathVariable Long tripId,
            @RequestBody TripRecommendationResponse recommendation,
            Principal principal
    ) {
        return tripApplicationService.saveRecommendation(principal.getName(), tripId, recommendation);
    }

}
