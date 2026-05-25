package xyz.email2trip.server.service;

import xyz.email2trip.api.AirportDetails;
import xyz.email2trip.api.EnrichedFlightSegment;
import xyz.email2trip.api.EnrichedTrainSegment;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class TripDestinationInference {

    private TripDestinationInference() {
    }

    static Destination inferFlightDestination(List<EnrichedFlightSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return new Destination(null, null, null, null);
        }

        List<Location> route = new ArrayList<>();
        route.add(Location.from(segments.getFirst().departureAirport()));
        segments.stream()
                .map(EnrichedFlightSegment::arrivalAirport)
                .map(Location::from)
                .forEach(route::add);
        return inferDestination(route);
    }

    static Destination inferTrainDestination(List<EnrichedTrainSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return new Destination(null, null, null, null);
        }

        List<Location> route = new ArrayList<>();
        EnrichedTrainSegment firstSegment = segments.getFirst();
        route.add(new Location(
                firstSegment.originCity(),
                firstSegment.originCountryCode(),
                firstSegment.originCountryName(),
                firstSegment.originStation()
        ));
        segments.stream()
                .map(segment -> new Location(
                        segment.destinationCity(),
                        segment.destinationCountryCode(),
                        segment.destinationCountryName(),
                        segment.destinationStation()
                ))
                .forEach(route::add);
        return inferDestination(route);
    }

    private static Destination inferDestination(List<Location> rawRoute) {
        List<Location> route = compactRoute(rawRoute);
        if (route.size() < 2) {
            return new Destination(null, null, null, null);
        }

        Location origin = route.getFirst();
        Location destination = samePlace(origin, route.getLast())
                ? route.get(route.size() / 2)
                : route.getLast();
        return new Destination(
                destination.city(),
                destination.countryCode(),
                destination.countryName(),
                destination.fallbackName()
        );
    }

    private static List<Location> compactRoute(List<Location> rawRoute) {
        List<Location> route = new ArrayList<>();
        for (Location location : rawRoute) {
            if (location == null || !location.hasLabel()) {
                continue;
            }
            if (route.isEmpty() || !samePlace(route.getLast(), location)) {
                route.add(location);
            }
        }
        return List.copyOf(route);
    }

    private static boolean samePlace(Location left, Location right) {
        return left != null
                && right != null
                && Objects.equals(left.label(), right.label())
                && Objects.equals(left.countryName(), right.countryName());
    }

    record Destination(String city, String countryCode, String countryName, String fallbackName) {
    }

    private record Location(String city, String countryCode, String countryName, String fallbackName) {
        static Location from(AirportDetails airport) {
            if (airport == null) {
                return null;
            }
            return new Location(airport.city(), airport.countryCode(), airport.countryName(), null);
        }

        boolean hasLabel() {
            return label() != null && !label().isBlank();
        }

        String label() {
            return city == null || city.isBlank() ? fallbackName : city;
        }
    }

}
