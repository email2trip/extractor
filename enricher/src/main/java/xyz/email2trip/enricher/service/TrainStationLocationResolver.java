package xyz.email2trip.enricher.service;

import java.util.Optional;

public interface TrainStationLocationResolver {

    Optional<TrainStationLocation> resolve(Double latitude, Double longitude);

}
