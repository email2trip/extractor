package xyz.email2trip.enricher.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.email2trip.enricher.model.TrainStopLookupRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainStopRepositoryTest {

    private TrainStopRepository repository;

    @BeforeEach
    void setUp() throws Exception {
        repository = TrainStopRepository.loadFromClasspath();
    }

    @Test
    void shouldResolveStopsByName() {
        TrainStopLookupRecord edmonton = repository.findByName("EDMONTON").orElseThrow();
        assertEquals("Edmonton", edmonton.name());
        assertNotNull(edmonton.latitude());
        assertNotNull(edmonton.longitude());

        TrainStopLookupRecord wien = repository.findByName("Wien Hbf").orElseThrow();
        assertEquals("Wien Hbf", wien.name());
        assertNotNull(wien.latitude());
        assertNotNull(wien.longitude());

        TrainStopLookupRecord viennaAlias = repository.findByName("Vienna, Hbf").orElseThrow();
        assertEquals("Wien Hbf", viennaAlias.name());
        assertEquals(wien.latitude(), viennaAlias.latitude());
        assertEquals(wien.longitude(), viennaAlias.longitude());

        assertTrue(repository.findByName("Vienna").isEmpty());

        TrainStopLookupRecord pragueAlias = repository.findByName("Prague, MS").orElseThrow();
        assertEquals("Praha hl.n.", pragueAlias.name());
        assertNotNull(pragueAlias.latitude());
        assertNotNull(pragueAlias.longitude());

        TrainStopLookupRecord pragueMainStationAlias = repository.findByName("Prague, hl.n").orElseThrow();
        assertEquals("Praha hl.n.", pragueMainStationAlias.name());
        assertEquals(pragueAlias.latitude(), pragueMainStationAlias.latitude());
        assertEquals(pragueAlias.longitude(), pragueMainStationAlias.longitude());
    }

    @Test
    void shouldReturnEmptyForUnknownStop() {
        assertTrue(repository.findByName("Constitución").isEmpty());
    }

}
