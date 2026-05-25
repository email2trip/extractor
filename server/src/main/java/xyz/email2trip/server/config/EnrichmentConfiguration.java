package xyz.email2trip.server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.email2trip.enricher.repository.AirlineRepository;
import xyz.email2trip.enricher.repository.AirportRepository;
import xyz.email2trip.enricher.repository.CanadaTrainNetworkShapeRepository;
import xyz.email2trip.enricher.repository.TrainNetworkShapeRepository;
import xyz.email2trip.enricher.repository.TrainStopRepository;
import xyz.email2trip.enricher.service.TrainStationLocationResolver;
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
    TrainStopRepository trainStopRepository() throws IOException {
        return TrainStopRepository.loadFromClasspath();
    }

    @Bean
    TrainNetworkShapeRepository canadaTrainNetworkShapeRepository() throws IOException {
        return CanadaTrainNetworkShapeRepository.loadFromClasspath();
    }

    @Bean
    TripEnrichmentService tripEnrichmentService(
            AirportRepository airportRepository,
            AirlineRepository airlineRepository,
            TrainStopRepository trainStopRepository,
            TrainStationLocationResolver trainStationLocationResolver
    ) {
        return new TripEnrichmentService(
                airportRepository,
                airlineRepository,
                trainStopRepository,
                trainStationLocationResolver
        );
    }

}
