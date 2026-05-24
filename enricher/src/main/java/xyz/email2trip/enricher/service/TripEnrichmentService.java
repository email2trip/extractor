package xyz.email2trip.enricher.service;

import xyz.email2trip.api.AirlineDetails;
import xyz.email2trip.api.AirportDetails;
import xyz.email2trip.api.EnrichedFlightSegment;
import xyz.email2trip.api.EnrichedTrainSegment;
import xyz.email2trip.api.TrainTripEnrichment;
import xyz.email2trip.api.TripEnrichment;
import xyz.email2trip.enricher.model.AirlineLookupRecord;
import xyz.email2trip.enricher.model.AirportLookupRecord;
import xyz.email2trip.enricher.model.TrainStopLookupRecord;
import xyz.email2trip.enricher.repository.AirlineRepository;
import xyz.email2trip.enricher.repository.AirportRepository;
import xyz.email2trip.enricher.repository.TrainStopRepository;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.TrainExtractionResult;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class TripEnrichmentService {

    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;
    private final TrainStopRepository trainStopRepository;

    public TripEnrichmentService(
            AirportRepository airportRepository,
            AirlineRepository airlineRepository,
            TrainStopRepository trainStopRepository) {
        this.airportRepository = airportRepository;
        this.airlineRepository = airlineRepository;
        this.trainStopRepository = trainStopRepository;
    }

    public TripEnrichment enrich(FlightExtractionResult extraction) {
        if (extraction == null || extraction.segments() == null || extraction.segments().isEmpty()) {
            return new TripEnrichment(List.of());
        }
        List<EnrichedFlightSegment> segments = extraction.segments().stream()
                .map(this::enrichSegment)
                .toList();
        return new TripEnrichment(segments);
    }

    public TrainTripEnrichment enrich(TrainExtractionResult extraction) {
        if (extraction == null || extraction.segments() == null || extraction.segments().isEmpty()) {
            return new TrainTripEnrichment(List.of());
        }
        List<EnrichedTrainSegment> segments = extraction.segments().stream()
                .map(this::enrichTrainSegment)
                .toList();
        return new TrainTripEnrichment(segments);
    }

    private EnrichedFlightSegment enrichSegment(FlightExtractionResult.FlightSegment segment) {
        return new EnrichedFlightSegment(
                segment.flightNumber(),
                segment.departureDate(),
                segment.departureTime(),
                airportRepository.findByIataCode(segment.departureAirport())
                        .map(TripEnrichmentService::toAirportDetails)
                        .orElse(null),
                airportRepository.findByIataCode(segment.arrivalAirport())
                        .map(TripEnrichmentService::toAirportDetails)
                        .orElse(null),
                findAirline(segment.flightNumber())
                        .map(TripEnrichmentService::toAirlineDetails)
                        .orElse(null)
        );
    }

    private Optional<AirlineLookupRecord> findAirline(String flightNumber) {
        String normalizedFlightNumber = normalizeFlightNumber(flightNumber);
        if (normalizedFlightNumber == null || normalizedFlightNumber.length() < 2) {
            return Optional.empty();
        }
        return airlineRepository.findByCode(normalizedFlightNumber.substring(0, 2));
    }

    private EnrichedTrainSegment enrichTrainSegment(TrainExtractionResult.TrainSegment segment) {
        TrainStopLookupRecord origin = trainStopRepository.findByName(segment.originStation()).orElse(null);
        TrainStopLookupRecord destination = trainStopRepository.findByName(segment.destinationStation()).orElse(null);
        return new EnrichedTrainSegment(
                origin == null ? segment.originStation() : origin.name(),
                origin == null ? null : origin.latitude(),
                origin == null ? null : origin.longitude(),
                destination == null ? segment.destinationStation() : destination.name(),
                destination == null ? null : destination.latitude(),
                destination == null ? null : destination.longitude(),
                segment.departureDate(),
                segment.departureTime()
        );
    }

    private static String normalizeFlightNumber(String flightNumber) {
        if (flightNumber == null) {
            return null;
        }
        String normalized = flightNumber.replaceAll("\\s+", "").trim().toUpperCase();
        return normalized.isEmpty() ? null : normalized;
    }

    private static AirportDetails toAirportDetails(AirportLookupRecord airport) {
        return new AirportDetails(
                airport.iataCode(),
                airport.name(),
                airport.city(),
                airport.countryCode(),
                airport.countryName(),
                airport.latitude(),
                airport.longitude(),
                airport.homeLink(),
                airport.wikipediaLink()
        );
    }

    private static AirlineDetails toAirlineDetails(AirlineLookupRecord airline) {
        return new AirlineDetails(
                airline.code(),
                airline.name(),
                airline.alias(),
                airline.country(),
                countryCodeFor(airline.country())
        );
    }

    private static String countryCodeFor(String countryName) {
        if (countryName == null || countryName.isBlank()) {
            return null;
        }
        for (String isoCountry : Locale.getISOCountries()) {
            Locale locale = Locale.of("", isoCountry);
            if (countryName.equalsIgnoreCase(locale.getDisplayCountry(Locale.ENGLISH))) {
                return isoCountry;
            }
        }
        return null;
    }

}
