package xyz.email2trip.server.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(NominatimProperties.class)
public class GeocodingConfiguration {

    @Bean
    RestClient nominatimRestClient(RestClient.Builder restClientBuilder, NominatimProperties properties) {
        return restClientBuilder
                .baseUrl(properties.baseUrl())
                .defaultHeader("User-Agent", properties.userAgent())
                .build();
    }

}
