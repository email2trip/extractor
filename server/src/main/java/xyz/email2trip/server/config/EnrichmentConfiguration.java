package xyz.email2trip.server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.email2trip.enricher.repository.AirlineRepository;
import xyz.email2trip.enricher.repository.AirportRepository;
import xyz.email2trip.enricher.service.TripEnrichmentService;

import java.io.IOException;

@Configuration
public class EnrichmentConfiguration {

    @Bean
    AirportRepository airportRepository() throws IOException {
        return AirportRepository.loadFromClasspath();
    }

    @Bean
    AirlineRepository airlineRepository() throws IOException {
        return AirlineRepository.loadFromClasspath();
    }

    @Bean
    TripEnrichmentService tripEnrichmentService(
            AirportRepository airportRepository,
            AirlineRepository airlineRepository
    ) {
        return new TripEnrichmentService(airportRepository, airlineRepository);
    }

}
