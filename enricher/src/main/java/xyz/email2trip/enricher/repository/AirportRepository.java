package xyz.email2trip.enricher.repository;

import xyz.email2trip.common.csv.CsvLineParser;
import xyz.email2trip.enricher.model.AirportLookupRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AirportRepository extends AbstractCsvLookupRepository<AirportLookupRecord> {

    private static final String AIRPORTS_RESOURCE = "dataset/airports.csv";

    private AirportRepository(Map<String, AirportLookupRecord> airportsByIataCode) {
        super(airportsByIataCode);
    }

    public static AirportRepository loadFromClasspath() throws IOException {
        try (var inputStream = openClasspathResource(AirportRepository.class, AIRPORTS_RESOURCE);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IllegalStateException("The airports dataset is empty.");
            }
            Map<String, Integer> indexesByHeader = headerIndexes(headerLine);
            Map<String, AirportLookupRecord> airports = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> columns = CsvLineParser.parse(line);
                String airportType = cleanValue(valueAt(columns, indexesByHeader, "type"));
                if (!isSupportedAirportType(airportType)) {
                    continue;
                }
                String iataCode = normalizeCode(valueAt(columns, indexesByHeader, "iata_code"));
                if (iataCode == null || iataCode.length() != 3) {
                    continue;
                }
                AirportLookupRecord candidate = new AirportLookupRecord(
                        iataCode,
                        cleanValue(valueAt(columns, indexesByHeader, "name")),
                        cleanMunicipality(valueAt(columns, indexesByHeader, "municipality")),
                        normalizeCode(valueAt(columns, indexesByHeader, "iso_country")),
                        countryName(normalizeCode(valueAt(columns, indexesByHeader, "iso_country"))),
                        parseCoordinate(valueAt(columns, indexesByHeader, "latitude_deg")),
                        parseCoordinate(valueAt(columns, indexesByHeader, "longitude_deg")),
                        cleanValue(valueAt(columns, indexesByHeader, "home_link")),
                        cleanValue(valueAt(columns, indexesByHeader, "wikipedia_link"))
                );
                airports.putIfAbsent(iataCode, candidate);
            }
            return new AirportRepository(airports);
        }
    }

    public Optional<AirportLookupRecord> findByIataCode(String code) {
        return findRecordByCode(code);
    }

    private static Map<String, Integer> headerIndexes(String headerLine) {
        List<String> headers = CsvLineParser.parse(headerLine);
        Map<String, Integer> indexesByHeader = new HashMap<>();
        for (int index = 0; index < headers.size(); index++) {
            indexesByHeader.put(headers.get(index), index);
        }
        return indexesByHeader;
    }

    private static String valueAt(List<String> columns, Map<String, Integer> indexesByHeader, String columnName) {
        Integer index = indexesByHeader.get(columnName);
        if (index == null || index >= columns.size()) {
            return null;
        }
        return columns.get(index);
    }

    private static boolean isSupportedAirportType(String airportType) {
        return "large_airport".equals(airportType) || "medium_airport".equals(airportType);
    }

    private static Double parseCoordinate(String value) {
        String normalized = cleanValue(value);
        if (normalized == null) {
            return null;
        }
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String cleanMunicipality(String value) {
        String municipality = cleanValue(value);
        if (municipality == null) {
            return null;
        }
        String withoutQualifier = municipality.replaceFirst("\\s*\\([^)]*\\)\\s*$", "").trim();
        return withoutQualifier.isBlank() ? null : withoutQualifier;
    }

    private static String countryName(String countryCode) {
        if (countryCode == null) {
            return null;
        }
        String displayCountry = Locale.of("", countryCode).getDisplayCountry(Locale.ENGLISH);
        return displayCountry.isBlank() ? null : displayCountry;
    }

}
