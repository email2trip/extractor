package xyz.email2trip.enricher.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.email2trip.enricher.model.AirlineLookupRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirlineRepositoryTest {

    private AirlineRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        repository = AirlineRepository.loadFromClasspath();
    }

    @Test
    void shouldResolveActiveAirlineByFlightCodePrefix() {
        AirlineLookupRecord airline = repository.findByCode("AC").orElseThrow();
        assertEquals("AC", airline.code());
        assertEquals("Air Canada", airline.name());
        assertNull(airline.alias());
        assertEquals("Canada", airline.country());
    }

    @Test
    void shouldReturnEmptyForUnknownAirlineCode() {
        assertTrue(repository.findByCode("__").isEmpty());
    }

}
