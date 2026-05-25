package xyz.email2trip.enricher.model;

import java.util.List;

public record TrainNetworkShape(
        String id,
        List<TrainNetworkPoint> points
) {
}
