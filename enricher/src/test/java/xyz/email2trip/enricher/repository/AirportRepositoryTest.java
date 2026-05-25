package xyz.email2trip.enricher.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.email2trip.enricher.model.AirportLookupRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirportRepositoryTest {

    private AirportRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        repository = AirportRepository.loadFromClasspath();
    }

    @Test
    void shouldResolveAirportByIataCode() {
        AirportLookupRecord airport = repository.findByIataCode("YUL").orElseThrow();
        assertEquals("YUL", airport.iataCode());
        assertEquals("Montreal / Pierre Elliott Trudeau International Airport", airport.name());
        assertEquals("Montréal", airport.city());
        assertEquals("CA", airport.countryCode());
        assertEquals("Canada", airport.countryName());
        assertNotNull(airport.latitude());
        assertNotNull(airport.longitude());
        assertNotNull(airport.homeLink());
        assertNotNull(airport.wikipediaLink());
    }

    @Test
    void shouldRemoveTrailingParentheticalQualifierFromMunicipality() {
        AirportLookupRecord airport = repository.findByIataCode("CDG").orElseThrow();
        assertEquals("Paris", airport.city());
        assertEquals("France", airport.countryName());
    }

    @Test
    void shouldReturnEmptyForUnknownAirportCode() {
        assertTrue(repository.findByIataCode("PB").isEmpty());
    }

}
