package xyz.email2trip.enricher.repository;

import xyz.email2trip.common.csv.CsvLineParser;
import xyz.email2trip.enricher.model.TrainStopLookupRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static xyz.email2trip.common.train.TrainStationNameUtils.aliasVariants;
import static xyz.email2trip.common.train.TrainStationNameUtils.isSingleToken;
import static xyz.email2trip.common.train.TrainStationNameUtils.normalizeLookupName;
import static xyz.email2trip.common.train.TrainStationNameUtils.sanitizeStationName;
import static xyz.email2trip.common.train.TrainStationNameUtils.suffixAfterFirstToken;

public class TrainStopRepository {

    private static final List<String> STOP_RESOURCES = List.of(
            "dataset/trains/ca/stops.txt",
            "dataset/trains/eu/stops.txt"
    );
    private static final List<String> STATION_RESOURCES = List.of(
            "dataset/trains/eu/stations.csv"
    );
    private static final List<String> STATION_STOP_ID_COLUMNS = List.of(
            "db_id",
            "obb_id",
            "uic",
            "uic8_sncf"
    );
    private static final List<String> STATION_ALIAS_COLUMNS = List.of(
            "info:en"
    );

    private final Map<String, TrainStopLookupRecord> stopsByName;

    private TrainStopRepository(Map<String, TrainStopLookupRecord> stopsByName) {
        this.stopsByName = Map.copyOf(stopsByName);
    }

    public static TrainStopRepository loadFromClasspath() throws IOException {
        Map<String, TrainStopLookupRecord> stops = new HashMap<>();
        Map<String, TrainStopLookupRecord> stopsById = new HashMap<>();
        for (String resource : STOP_RESOURCES) {
            loadStopResource(resource, stops, stopsById);
        }
        for (String resource : STATION_RESOURCES) {
            loadStationAliases(resource, stops, stopsById);
        }
        return new TrainStopRepository(stops);
    }

    public Optional<TrainStopLookupRecord> findByName(String stationName) {
        return Optional.ofNullable(stopsByName.get(normalizeName(stationName)));
    }

    private static void loadStopResource(
            String resource,
            Map<String, TrainStopLookupRecord> stopsByName,
            Map<String, TrainStopLookupRecord> stopsById
    ) throws IOException {
        try (var inputStream = AbstractCsvLookupRepository.openClasspathResource(TrainStopRepository.class, resource);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalStateException("The train stops dataset is empty: " + resource);
            }
            Map<String, Integer> headerIndexes = headerIndexes(headerLine);
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> columns = CsvLineParser.parse(line);
                String stopName = valueAt(columns, headerIndexes, "stop_name");
                Double latitude = parseCoordinate(valueAt(columns, headerIndexes, "stop_lat"));
                Double longitude = parseCoordinate(valueAt(columns, headerIndexes, "stop_lon"));
                if (stopName == null || latitude == null || longitude == null) {
                    continue;
                }
                TrainStopLookupRecord record = new TrainStopLookupRecord(
                        valueAt(columns, headerIndexes, "stop_id"),
                        stopName,
                        latitude,
                        longitude
                );
                stopsByName.putIfAbsent(normalizeName(stopName), record);
                if (record.id() != null) {
                    stopsById.putIfAbsent(record.id(), record);
                }
            }
        }
    }

    private static void loadStationAliases(
            String resource,
            Map<String, TrainStopLookupRecord> stopsByName,
            Map<String, TrainStopLookupRecord> stopsById
    ) throws IOException {
        try (var inputStream = AbstractCsvLookupRepository.openClasspathResource(TrainStopRepository.class, resource);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalStateException("The train stations dataset is empty: " + resource);
            }
            Map<String, Integer> headerIndexes = headerIndexes(headerLine, ';');
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> columns = CsvLineParser.parse(line, ';');
                String stationName = sanitizeStationName(valueAt(columns, headerIndexes, "name"));
                TrainStopLookupRecord record = stopRecordForStation(stationName, columns, headerIndexes, stopsByName, stopsById);
                if (record == null) {
                    continue;
                }
                for (String alias : stationAliases(stationName, columns, headerIndexes)) {
                    stopsByName.putIfAbsent(normalizeName(alias), record);
                }
            }
        }
    }

    private static Map<String, Integer> headerIndexes(String headerLine) {
        return headerIndexes(headerLine, ',');
    }

    private static Map<String, Integer> headerIndexes(String headerLine, char separator) {
        List<String> headers = CsvLineParser.parse(headerLine, separator);
        Map<String, Integer> indexes = new HashMap<>();
        for (int index = 0; index < headers.size(); index++) {
            indexes.put(headers.get(index), index);
        }
        return indexes;
    }

    private static String valueAt(List<String> columns, Map<String, Integer> headerIndexes, String columnName) {
        Integer index = headerIndexes.get(columnName);
        return index == null || index >= columns.size() ? null : AbstractCsvLookupRepository.cleanValue(columns.get(index));
    }

    private static TrainStopLookupRecord stopRecordForStation(
            String stationName,
            List<String> columns,
            Map<String, Integer> headerIndexes,
            Map<String, TrainStopLookupRecord> stopsByName,
            Map<String, TrainStopLookupRecord> stopsById
    ) {
        TrainStopLookupRecord record = stopsByName.get(normalizeName(stationName));
        if (record != null) {
            return record;
        }
        for (String stopIdColumn : STATION_STOP_ID_COLUMNS) {
            String stopId = valueAt(columns, headerIndexes, stopIdColumn);
            if (stopId == null) {
                continue;
            }
            record = stopsById.get(stopId);
            if (record != null) {
                return record;
            }
        }
        return null;
    }

    private static Set<String> stationAliases(
            String stationName,
            List<String> columns,
            Map<String, Integer> headerIndexes
    ) {
        Set<String> aliases = new LinkedHashSet<>();
        aliases.addAll(aliasVariants(stationName, stationName));
        for (String aliasColumn : STATION_ALIAS_COLUMNS) {
            String alias = sanitizeStationName(valueAt(columns, headerIndexes, aliasColumn));
            if (!alias.isBlank()) {
                aliases.addAll(aliasVariants(stationName, alias, shouldIncludeBareAlias(stationName, alias)));
            }
        }
        return aliases;
    }

    private static boolean shouldIncludeBareAlias(String stationName, String alias) {
        String cleanStationName = sanitizeStationName(stationName);
        String cleanAlias = sanitizeStationName(alias);
        return cleanAlias.equals(cleanStationName)
                || !isSingleToken(cleanAlias)
                || suffixAfterFirstToken(cleanStationName).isBlank();
    }

    private static Double parseCoordinate(String value) {
        String normalized = AbstractCsvLookupRepository.cleanValue(value);
        if (normalized == null) {
            return null;
        }
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String normalizeName(String value) {
        return normalizeLookupName(value);
    }

}
