package xyz.email2trip.enricher.repository;

import xyz.email2trip.enricher.model.TrainNetworkShape;

import java.util.List;

public interface TrainNetworkShapeRepository {

    String countryCode();

    List<TrainNetworkShape> findShapes();
}
