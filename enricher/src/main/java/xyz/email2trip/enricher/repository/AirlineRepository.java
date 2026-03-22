package xyz.email2trip.enricher.repository;

import xyz.email2trip.common.csv.CsvLineParser;
import xyz.email2trip.enricher.model.AirlineLookupRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AirlineRepository extends AbstractCsvLookupRepository<AirlineLookupRecord> {

    private static final String AIRLINES_RESOURCE = "dataset/airlines.csv";

    private AirlineRepository(Map<String, AirlineLookupRecord> airlinesByCode) {
        super(airlinesByCode);
    }

    public static AirlineRepository loadFromClasspath() throws IOException {
        try (var inputStream = openClasspathResource(AirlineRepository.class, AIRLINES_RESOURCE);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            Map<String, AirlineLookupRecord> byCode = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null) {
                List<String> columns = CsvLineParser.parse(line);
                if (columns.size() < 8) {
                    continue;
                }
                String code = normalizeCode(columns.get(3));
                if (code == null) {
                    continue;
                }
                String active = normalizeCode(columns.get(7));
                if (!"Y".equals(active)) {
                    continue;
                }
                AirlineLookupRecord airline = new AirlineLookupRecord(
                        code,
                        cleanValue(columns.get(1)),
                        cleanValue(columns.get(2)),
                        cleanValue(columns.get(6))
                );
                byCode.putIfAbsent(code, airline);
            }
            return new AirlineRepository(byCode);
        }
    }

    public Optional<AirlineLookupRecord> findByCode(String code) {
        return findRecordByCode(code);
    }

}
