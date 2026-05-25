package xyz.email2trip.server.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import xyz.email2trip.api.*;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.TrainExtractionResult;
import xyz.email2trip.server.security.User;
import xyz.email2trip.server.security.UserProfileService;
import xyz.email2trip.server.security.UserRegistrationService;
import xyz.email2trip.server.trip.*;

import java.io.IOException;
import java.util.*;

@Service
public class TripApplicationService {

    private final ExtractionApplicationService extractionApplicationService;
    private final RecommendationApplicationService recommendationApplicationService;
    private final TripRepository tripRepository;
    private final UserProfileService userProfileService;

    public TripApplicationService(
            ExtractionApplicationService extractionApplicationService,
            RecommendationApplicationService recommendationApplicationService,
            TripRepository tripRepository,
            UserProfileService userProfileService
    ) {
        this.extractionApplicationService = extractionApplicationService;
        this.recommendationApplicationService = recommendationApplicationService;
        this.tripRepository = tripRepository;
        this.userProfileService = userProfileService;
    }

    @Transactional(readOnly = true)
    public List<TripSummaryResponse> listTrips(String email) {
        String normalizedEmail = normalizeEmail(email);
        return tripRepository.findAllByUserEmailOrderByIdDesc(normalizedEmail)
                .stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TripSummaryResponse> findTripSummary(String email, Long tripId) {
        return findTrip(email, tripId).map(this::toSummaryResponse);
    }

    @Transactional(readOnly = true)
    public Optional<TripDetailResponse> findTripDetail(String email, Long tripId) {
        return findTrip(email, tripId).map(this::toDetailResponse);
    }

    @Transactional
    public TripCreationResponse createTrip(String email, MultipartFile file, String type) throws IOException {
        User user = userProfileService.getRequiredUser(normalizeEmail(email));
        TripType tripType = TripType.fromValue(type);
        ExtractionResponse extractionResponse = switch (tripType) {
            case FLIGHT -> extractionApplicationService.extractFlightFromEml(file);
            case TRAIN -> extractionApplicationService.extractTrainFromEml(file);
        };
        Trip trip = buildTrip(user, extractionResponse);
        Trip savedTrip = tripRepository.save(trip);
        return new TripCreationResponse(savedTrip.getId(), "/trips/" + savedTrip.getId());
    }

    @Transactional(readOnly = true)
    public TripRecommendationResponse generateRecommendation(
            String email,
            Long tripId,
            TripRecommendationGenerateRequest request
    ) {
        Trip trip = getRequiredTrip(email, tripId);
        validateDestination(trip, request.city(), request.country());

        TripRecommendationRequest recommendationRequest = new TripRecommendationRequest(
                request.city(),
                request.country(),
                request.days(),
                userProfileService.findInterests(email).stream().sorted().toList()
        );
        return recommendationApplicationService.recommend(recommendationRequest);
    }

    @Transactional
    public TripRecommendationResponse saveRecommendation(
            String email,
            Long tripId,
            TripRecommendationResponse recommendation
    ) {
        Trip trip = getRequiredTrip(email, tripId);
        validateDestination(trip, recommendation.city(), recommendation.country());
        validateRecommendation(recommendation);
        TripRecommendationResponse geocodedRecommendation =
                recommendationApplicationService.enrichWithCoordinates(recommendation);

        TripSavedRecommendation savedRecommendation = trip.findSavedRecommendation(
                        geocodedRecommendation.city(),
                        geocodedRecommendation.country()
                )
                .orElseGet(() -> {
                    TripSavedRecommendation createdRecommendation = new TripSavedRecommendation(
                            geocodedRecommendation.city(),
                            geocodedRecommendation.country(),
                            geocodedRecommendation.days()
                    );
                    trip.addSavedRecommendation(createdRecommendation);
                    return createdRecommendation;
                });

        TripRecommendationResponse existingResponse = savedRecommendation.toResponse();
        if (existingResponse.equals(geocodedRecommendation)) {
            return existingResponse;
        }

        if (!savedRecommendation.getItineraryDays().isEmpty()) {
            savedRecommendation.replaceItinerary(List.of());
            tripRepository.flush();
        }

        savedRecommendation.replaceItinerary(geocodedRecommendation.itinerary());
        tripRepository.save(trip);
        return savedRecommendation.toResponse();
    }

    @Transactional
    public TripDetailResponse renameTrip(String email, Long tripId, String name) {
        Trip trip = getRequiredTrip(email, tripId);
        trip.rename(name);
        tripRepository.save(trip);
        return toDetailResponse(trip);
    }

    @Transactional
    public void deleteTrip(String email, Long tripId) {
        Trip trip = getRequiredTrip(email, tripId);
        tripRepository.delete(trip);
    }

    private Optional<Trip> findTrip(String email, Long tripId) {
        return tripRepository.findByIdAndUserEmail(tripId, normalizeEmail(email));
    }

    private Trip getRequiredTrip(String email, Long tripId) {
        return findTrip(email, tripId)
                .orElseThrow(() -> new IllegalArgumentException("Trip not found."));
    }

    private Trip buildTrip(User user, ExtractionResponse extractionResponse) {
        return switch (extractionResponse.tripType()) {
            case FLIGHT -> buildFlightTrip(user, extractionResponse);
            case TRAIN -> buildTrainTrip(user, extractionResponse);
        };
    }

    private Trip buildFlightTrip(User user, ExtractionResponse extractionResponse) {
        List<EnrichedFlightSegment> segments = extractionResponse.enrichment() == null
                ? List.of()
                : extractionResponse.enrichment().segments();
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("The uploaded email did not produce any flight segments.");
        }
        TripDestinationInference.Destination destination = TripDestinationInference.inferFlightDestination(segments);
        String finalCity = destination.city();
        String finalCountry = destination.countryName();
        String startDate = segments.getFirst().departureDate();
        String endDate = segments.getLast().departureDate();

        Trip trip = new Trip(
                user,
                TripType.FLIGHT.value(),
                tripName(finalCity),
                extractionResponse.extraction() == null ? null : extractionResponse.extraction().passenger(),
                extractionResponse.extraction() == null ? null : extractionResponse.extraction().pnr(),
                startDate,
                endDate,
                finalCity,
                finalCountry
        );
        for (int index = 0; index < segments.size(); index++) {
            trip.addSegment(new TripSegment(index, segments.get(index)));
        }
        return trip;
    }

    private Trip buildTrainTrip(User user, ExtractionResponse extractionResponse) {
        List<EnrichedTrainSegment> segments = extractionResponse.trainEnrichment() == null
                ? List.of()
                : extractionResponse.trainEnrichment().segments();
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("The uploaded email did not produce any train segments.");
        }
        TripDestinationInference.Destination destination = TripDestinationInference.inferTrainDestination(segments);
        String finalCity = destination.city();
        String finalCountry = destination.countryName();
        String startDate = segments.getFirst().departureDate();
        String endDate = segments.getLast().departureDate();

        Trip trip = new Trip(
                user,
                TripType.TRAIN.value(),
                tripName(finalCity == null ? destination.fallbackName() : finalCity),
                extractionResponse.trainExtraction() == null ? null : extractionResponse.trainExtraction().passenger(),
                extractionResponse.trainExtraction() == null ? null : extractionResponse.trainExtraction().bookingCode(),
                startDate,
                endDate,
                finalCity,
                finalCountry
        );
        for (int index = 0; index < segments.size(); index++) {
            trip.addSegment(new TripSegment(index, segments.get(index)));
        }
        return trip;
    }

    private TripSummaryResponse toSummaryResponse(Trip trip) {
        return new TripSummaryResponse(
                trip.getId(),
                TripType.fromValue(trip.getTripType()),
                trip.getName(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getFinalDestinationCity(),
                finalDestinationCountryCode(trip),
                trip.getFinalDestinationCountry(),
                trip.getSegments().size(),
                trip.getSavedRecommendations().size()
        );
    }

    private String finalDestinationCountryCode(Trip trip) {
        return trip.getSegments().stream()
                .filter(segment -> Objects.equals(segment.getArrivalCity(), trip.getFinalDestinationCity())
                        && Objects.equals(segment.getArrivalCountryName(), trip.getFinalDestinationCountry()))
                .map(TripSegment::getArrivalCountryCode)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private TripDetailResponse toDetailResponse(Trip trip) {
        TripType tripType = TripType.fromValue(trip.getTripType());
        ExtractionResponse extraction = tripType.isTrain()
                ? toTrainExtractionResponse(trip)
                : toFlightExtractionResponse(trip);

        return new TripDetailResponse(
                trip.getId(),
                tripType,
                trip.getName(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getFinalDestinationCity(),
                trip.getFinalDestinationCountry(),
                extraction,
                trip.getSavedRecommendations().stream()
                        .map(TripSavedRecommendation::toResponse)
                        .toList()
        );
    }

    private ExtractionResponse toFlightExtractionResponse(Trip trip) {
        List<EnrichedFlightSegment> enrichedSegments = trip.getSegments().stream()
                .map(TripSegment::toEnrichedSegment)
                .toList();
        List<FlightExtractionResult.FlightSegment> extractionSegments = trip.getSegments().stream()
                .map(TripSegment::toExtractionSegment)
                .toList();

        return new ExtractionResponse(
                TripType.FLIGHT,
                null,
                new FlightExtractionResult(
                        trip.getPnr(),
                        trip.getPassenger(),
                        extractionSegments
                ),
                new TripEnrichment(enrichedSegments),
                null,
                null
        );
    }

    private ExtractionResponse toTrainExtractionResponse(Trip trip) {
        List<EnrichedTrainSegment> enrichedSegments = trip.getSegments().stream()
                .map(TripSegment::toEnrichedTrainSegment)
                .toList();
        List<TrainExtractionResult.TrainSegment> extractionSegments = trip.getSegments().stream()
                .map(TripSegment::toTrainExtractionSegment)
                .toList();

        return new ExtractionResponse(
                TripType.TRAIN,
                null,
                null,
                null,
                new TrainExtractionResult(
                        trip.getPnr(),
                        trip.getPassenger(),
                        extractionSegments
                ),
                new TrainTripEnrichment(enrichedSegments)
        );
    }

    private void validateDestination(Trip trip, String city, String country) {
        boolean matchesDestination = trip.getSegments().stream()
                .anyMatch(segment ->
                        Objects.equals(segment.getArrivalCity(), city)
                                && Objects.equals(segment.getArrivalCountryName(), country));
        if (!matchesDestination) {
            throw new IllegalArgumentException("Destination city does not belong to this trip.");
        }
    }

    private void validateRecommendation(TripRecommendationResponse recommendation) {
        if (recommendation == null) {
            throw new IllegalArgumentException("Recommendation payload is required.");
        }
        if (recommendation.city() == null || recommendation.city().isBlank()) {
            throw new IllegalArgumentException("City is required.");
        }
        if (recommendation.country() == null || recommendation.country().isBlank()) {
            throw new IllegalArgumentException("Country is required.");
        }
        if (recommendation.days() < 1) {
            throw new IllegalArgumentException("Days must be at least 1.");
        }
        if (recommendation.itinerary() == null || recommendation.itinerary().isEmpty()) {
            throw new IllegalArgumentException("Recommendation itinerary is required.");
        }
        if (recommendation.itinerary().size() != recommendation.days()) {
            throw new IllegalArgumentException("Recommendation days do not match the itinerary size.");
        }
    }

    private String tripName(String finalCity) {
        if (finalCity == null || finalCity.isBlank()) {
            return "Trip";
        }
        return "Trip to " + finalCity.trim();
    }

    private String normalizeEmail(String email) {
        return UserRegistrationService.normalizeEmail(email);
    }

}
