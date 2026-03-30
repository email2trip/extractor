package xyz.email2trip.server.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import xyz.email2trip.api.RecommendationDay;
import xyz.email2trip.api.RecommendationPlace;
import xyz.email2trip.api.TripRecommendationResponse;
import xyz.email2trip.server.config.NominatimProperties;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class PoiGeocodingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoiGeocodingService.class);
    private final RestClient nominatimRestClient;
    private final NominatimProperties properties;
    private final Map<String, Optional<Coordinates>> cache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "nominatim-geocoder");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicLong nextScheduledRequestAtMillis = new AtomicLong(0L);

    public PoiGeocodingService(RestClient nominatimRestClient, NominatimProperties properties) {
        this.nominatimRestClient = nominatimRestClient;
        this.properties = properties;
    }

    public TripRecommendationResponse enrich(TripRecommendationResponse recommendation) {
        if (recommendation == null || recommendation.itinerary() == null || recommendation.itinerary().isEmpty()) {
            return recommendation;
        }

        List<RecommendationDay> itinerary = recommendation.itinerary().stream()
                .map(day -> new RecommendationDay(
                        day.day(),
                        day.title(),
                        day.summary(),
                        enrichPlaces(day.places(), recommendation.city(), recommendation.country())
                ))
                .toList();

        return new TripRecommendationResponse(
                recommendation.city(),
                recommendation.country(),
                recommendation.days(),
                itinerary
        );
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    private List<RecommendationPlace> enrichPlaces(List<RecommendationPlace> places, String city, String country) {
        if (places == null || places.isEmpty()) {
            return List.of();
        }

        return places.stream()
                .map(place -> enrichPlace(place, city, country))
                .toList();
    }

    private RecommendationPlace enrichPlace(RecommendationPlace place, String city, String country) {
        if (place == null) {
            return null;
        }
        if (place.latitude() != null && place.longitude() != null) {
            return place;
        }

        Optional<Coordinates> coordinates = geocode(place.name(), city, country);
        return coordinates
                .map(value -> new RecommendationPlace(
                        place.name(),
                        place.description(),
                        place.category(),
                        value.latitude(),
                        value.longitude()
                ))
                .orElse(place);
    }

    private Optional<Coordinates> geocode(String placeName, String city, String country) {
        if (isBlank(placeName) || isBlank(city) || isBlank(country)) {
            return Optional.empty();
        }

        String cacheKey = cacheKey(placeName, city, country);
        return cache.computeIfAbsent(cacheKey, ignored -> lookup(placeName, city, country));
    }

    private Optional<Coordinates> lookup(String placeName, String city, String country) {
        long delayMillis = reserveDelayMillis();
        Future<Optional<Coordinates>> future;
        try {
            future = executor.schedule(
                    () -> performLookup(placeName, city, country),
                    delayMillis,
                    TimeUnit.MILLISECONDS
            );
        } catch (RejectedExecutionException exception) {
            LOGGER.warn("Geocoding executor rejected request for '{}', '{}', '{}'.", placeName, city, country);
            return Optional.empty();
        }
        try {
            return future.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Geocoding interrupted for '{}', '{}', '{}'.", placeName, city, country);
            return Optional.empty();
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            LOGGER.warn("Geocoding failed for '{}', '{}', '{}': {}",
                    placeName, city, country, cause == null ? exception.getMessage() : cause.getMessage());
            return Optional.empty();
        }
    }

    private Optional<Coordinates> performLookup(String placeName, String city, String country) {
        String query = "%s, %s, %s".formatted(placeName.trim(), city.trim(), country.trim());
        LOGGER.info("Geocoding query: {}", query);
        NominatimSearchResult[] results = nominatimRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search")
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", properties.maxResults())
                        .queryParam("q", query)
                .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(NominatimSearchResult[].class);

        if (results == null || results.length == 0) {
            LOGGER.info("No geocoding result for '{}'.", query);
            return Optional.empty();
        }

        NominatimSearchResult result = results[0];
        LOGGER.info(
                "Nominatim first result for '{}': lat={}, lon={}, displayName={}",
                query,
                result.latitude(),
                result.longitude(),
                result.displayName()
        );
        Double latitude = parseCoordinate(result.latitude());
        Double longitude = parseCoordinate(result.longitude());
        if (latitude == null || longitude == null) {
            LOGGER.warn("Nominatim returned invalid coordinates for '{}'.", query);
            return Optional.empty();
        }

        return Optional.of(new Coordinates(latitude, longitude));
    }

    private long reserveDelayMillis() {
        long intervalMillis = properties.minRequestInterval().toMillis();
        while (true) {
            long now = System.currentTimeMillis();
            long current = nextScheduledRequestAtMillis.get();
            long scheduledAt = Math.max(current, now);
            long nextScheduledAt = scheduledAt + intervalMillis;
            if (nextScheduledRequestAtMillis.compareAndSet(current, nextScheduledAt)) {
                return Math.max(0L, scheduledAt - now);
            }
        }
    }

    private String cacheKey(String placeName, String city, String country) {
        return normalize(placeName) + "|" + normalize(city) + "|" + normalize(country);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private Double parseCoordinate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private record Coordinates(Double latitude, Double longitude) {
    }

    private record NominatimSearchResult(
            @JsonProperty("lat") String latitude,
            @JsonProperty("lon") String longitude,
            @JsonProperty("display_name") String displayName
    ) {
    }

}
