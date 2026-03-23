package xyz.email2trip.enricher.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.email2trip.api.EnrichedFlightSegment;
import xyz.email2trip.api.TripEnrichment;
import xyz.email2trip.enricher.repository.AirlineRepository;
import xyz.email2trip.enricher.repository.AirportRepository;
import xyz.email2trip.model.FlightExtractionResult;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TripEnrichmentServiceTest {

    private TripEnrichmentService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new TripEnrichmentService(
                AirportRepository.loadFromClasspath(),
                AirlineRepository.loadFromClasspath()
        );
    }

    // flight_025.eml
    @Test
    void shouldEnrichSegmentsWithAirportAndAirlineMetadata() {
        FlightExtractionResult extraction = new FlightExtractionResult(
                "1AB2CD",
                "Martin Miles Young",
                List.of(
                        new FlightExtractionResult.FlightSegment(
                                "AC1795", "YQB", "YYZ", "2022-07-24", "10:50"),
                        new FlightExtractionResult.FlightSegment(
                                "AC8909", "YYZ", "ORD", "2022-07-24", "14:55")),
                new FlightExtractionResult.RawFlightExtraction(Set.of(), Set.of(), Set.of(), Set.of(), Set.of())
        );

        TripEnrichment enrichment = service.enrich(extraction);

        assertEquals(2, enrichment.segments().size());

        EnrichedFlightSegment firstSegment = enrichment.segments().getFirst();
        assertEquals("Quebec Jean Lesage International Airport", firstSegment.departureAirport().name());
        assertEquals("Quebec", firstSegment.departureAirport().city());
        assertEquals("Canada", firstSegment.departureAirport().countryName());
        assertEquals("Air Canada", firstSegment.airline().name());
        assertEquals("AC", firstSegment.airline().code());
        assertNotNull(firstSegment.departureAirport().latitude());
        assertNotNull(firstSegment.departureAirport().longitude());

        EnrichedFlightSegment secondSegment = enrichment.segments().getLast();
        assertEquals("Chicago O'Hare International Airport", secondSegment.arrivalAirport().name());
        assertEquals("Chicago", secondSegment.arrivalAirport().city());
        assertEquals("United States", secondSegment.arrivalAirport().countryName());
        assertEquals("Air Canada", secondSegment.airline().name());
        assertEquals("AC", secondSegment.airline().code());
        assertNotNull(secondSegment.arrivalAirport().latitude());
        assertNotNull(secondSegment.arrivalAirport().longitude());
    }

}
