package xyz.email2trip.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "geocoding.nominatim")
public record NominatimProperties(
        String baseUrl,
        String userAgent,
        int maxResults,
        Duration minRequestInterval
) {
}
