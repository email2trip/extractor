package xyz.email2trip.server.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import xyz.email2trip.enricher.service.TrainStationLocation;
import xyz.email2trip.enricher.service.TrainStationLocationResolver;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrainStationNominatimLocationResolver implements TrainStationLocationResolver {

    private static final Logger LOGGER = LoggerFactory.getLogger(TrainStationNominatimLocationResolver.class);

    private final RestClient nominatimRestClient;
    private final NominatimRequestScheduler requestScheduler;
    private final Map<String, Optional<TrainStationLocation>> cache = new ConcurrentHashMap<>();

    public TrainStationNominatimLocationResolver(
            RestClient nominatimRestClient,
            NominatimRequestScheduler requestScheduler
    ) {
        this.nominatimRestClient = nominatimRestClient;
        this.requestScheduler = requestScheduler;
    }

    @Override
    public Optional<TrainStationLocation> resolve(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return Optional.empty();
        }
        return cache.computeIfAbsent(cacheKey(latitude, longitude), ignored ->
                requestScheduler.submit("train station reverse geocoding %s,%s".formatted(latitude, longitude),
                        () -> reverseGeocode(latitude, longitude)));
    }

    private Optional<TrainStationLocation> reverseGeocode(Double latitude, Double longitude) {
        LOGGER.info("Reverse geocoding train station coordinates: {}, {}", latitude, longitude);
        NominatimReverseResult result = nominatimRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/reverse")
                        .queryParam("format", "jsonv2")
                        .queryParam("addressdetails", 1)
                        .queryParam("accept-language", "en")
                        .queryParam("zoom", 10)
                        .queryParam("lat", latitude)
                        .queryParam("lon", longitude)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(NominatimReverseResult.class);

        if (result == null || result.address() == null) {
            LOGGER.info("No reverse geocoding result for train station coordinates: {}, {}", latitude, longitude);
            return Optional.empty();
        }

        NominatimAddress address = result.address();
        String city = firstNonBlank(
                address.city(),
                address.town(),
                address.village(),
                address.municipality(),
                address.hamlet(), // aldea
                address.locality(),
                address.county()
        );
        String countryCode = normalizeCountryCode(address.countryCode());
        String countryName = blankToNull(address.country());
        if (city == null || countryName == null) {
            LOGGER.info(
                    "Reverse geocoding did not return enough location metadata for train station coordinates {}, {}.",
                    latitude,
                    longitude
            );
            return Optional.empty();
        }

        return Optional.of(new TrainStationLocation(city, countryCode, countryName));
    }

    private String cacheKey(Double latitude, Double longitude) {
        return String.format(Locale.ROOT, "%.6f|%.6f", latitude, longitude);
    }

    private String normalizeCountryCode(String value) {
        String normalized = blankToNull(value);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            String normalized = blankToNull(value);
            if (normalized != null) {
                return normalized;
            }
        }
        return null;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record NominatimReverseResult(
            NominatimAddress address
    ) {
    }

    private record NominatimAddress(
            String city,
            String town,
            String village,
            String municipality,
            String hamlet,
            String locality,
            String county,
            String country,
            @JsonProperty("country_code") String countryCode
    ) {
    }

}
