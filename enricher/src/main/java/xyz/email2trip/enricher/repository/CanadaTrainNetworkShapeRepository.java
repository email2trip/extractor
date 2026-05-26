package xyz.email2trip.enricher.repository;

import xyz.email2trip.common.csv.CsvLineParser;
import xyz.email2trip.enricher.model.TrainNetworkPoint;
import xyz.email2trip.enricher.model.TrainNetworkShape;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CanadaTrainNetworkShapeRepository implements TrainNetworkShapeRepository {

    private static final String COUNTRY_CODE = "ca";
    private static final String SHAPES_RESOURCE = "dataset/trains/ca/shapes.txt";
    private static final int MAX_POINTS_PER_SHAPE = 350;
    private static final int SHAPE_ID_INDEX = 0;
    private static final int SHAPE_PT_LAT_INDEX = 1;
    private static final int SHAPE_PT_LON_INDEX = 2;
    private static final int SHAPE_PT_SEQUENCE_INDEX = 3;

    private final List<TrainNetworkShape> shapes;

    private CanadaTrainNetworkShapeRepository(List<TrainNetworkShape> shapes) {
        this.shapes = List.copyOf(shapes);
    }

    public static CanadaTrainNetworkShapeRepository loadFromClasspath() throws IOException {
        return new CanadaTrainNetworkShapeRepository(loadShapes(SHAPES_RESOURCE));
    }

    @Override
    public String countryCode() {
        return COUNTRY_CODE;
    }

    @Override
    public List<TrainNetworkShape> findShapes() {
        return shapes;
    }

    private static List<TrainNetworkShape> loadShapes(String resource) throws IOException {
        Map<String, List<ShapePoint>> pointsByShape = new HashMap<>();
        try (var inputStream = AbstractCsvLookupRepository.openClasspathResource(CanadaTrainNetworkShapeRepository.class, resource);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                List<String> columns = CsvLineParser.parse(line);
                ShapePoint point = parseShapePoint(resource, lineNumber, columns);
                pointsByShape.computeIfAbsent(point.shapeId(), ignored -> new ArrayList<>())
                        .add(point);
            }
        }

        return pointsByShape.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new TrainNetworkShape(entry.getKey(), sampledPoints(entry.getValue())))
                .filter(shape -> shape.points().size() >= 2)
                .toList();
    }

    private static ShapePoint parseShapePoint(String resource, int lineNumber, List<String> columns) throws IOException {
        String shapeId = columns.get(SHAPE_ID_INDEX).trim();
        try {
            Double latitude = Double.parseDouble(columns.get(SHAPE_PT_LAT_INDEX));
            Double longitude = Double.parseDouble(columns.get(SHAPE_PT_LON_INDEX));
            int sequence = Integer.parseInt(columns.get(SHAPE_PT_SEQUENCE_INDEX));
            return new ShapePoint(shapeId, sequence, latitude, longitude);
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid numeric shape value in " + resource + " at line " + lineNumber, exception);
        }
    }

    private static List<TrainNetworkPoint> sampledPoints(List<ShapePoint> sourcePoints) {
        sourcePoints.sort(Comparator.comparingInt(ShapePoint::sequence));
        if (sourcePoints.size() <= MAX_POINTS_PER_SHAPE) {
            return sourcePoints.stream()
                    .map(point -> new TrainNetworkPoint(point.latitude(), point.longitude()))
                    .toList();
        }

        int step = (int) Math.ceil(sourcePoints.size() / (double) MAX_POINTS_PER_SHAPE);
        List<TrainNetworkPoint> sampled = new ArrayList<>();
        for (int index = 0; index < sourcePoints.size(); index += step) {
            ShapePoint point = sourcePoints.get(index);
            sampled.add(new TrainNetworkPoint(point.latitude(), point.longitude()));
        }
        ShapePoint last = sourcePoints.getLast();
        TrainNetworkPoint lastPoint = new TrainNetworkPoint(last.latitude(), last.longitude());
        if (!sampled.getLast().equals(lastPoint)) {
            sampled.add(lastPoint);
        }
        return sampled;
    }

    private record ShapePoint(String shapeId, int sequence, Double latitude, Double longitude) {
    }
}
