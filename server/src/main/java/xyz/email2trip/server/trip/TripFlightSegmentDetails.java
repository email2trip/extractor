package xyz.email2trip.server.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import xyz.email2trip.api.AirlineDetails;
import xyz.email2trip.api.AirportDetails;
import xyz.email2trip.api.EnrichedFlightSegment;

@Entity
@Table(name = "trip_flight_segment_details")
public class TripFlightSegmentDetails {

    @Id
    @Column(name = "segment_id")
    private Long segmentId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "segment_id")
    private TripSegment segment;

    @Column(name = "departure_airport_code")
    private String departureAirportCode;

    @Column(name = "departure_airport_name")
    private String departureAirportName;

    @Column(name = "departure_city")
    private String departureCity;

    @Column(name = "departure_country_code")
    private String departureCountryCode;

    @Column(name = "departure_country_name")
    private String departureCountryName;

    @Column(name = "departure_latitude")
    private Double departureLatitude;

    @Column(name = "departure_longitude")
    private Double departureLongitude;

    @Column(name = "departure_home_link")
    private String departureHomeLink;

    @Column(name = "departure_wikipedia_link")
    private String departureWikipediaLink;

    @Column(name = "arrival_airport_code")
    private String arrivalAirportCode;

    @Column(name = "arrival_airport_name")
    private String arrivalAirportName;

    @Column(name = "arrival_city")
    private String arrivalCity;

    @Column(name = "arrival_country_code")
    private String arrivalCountryCode;

    @Column(name = "arrival_country_name")
    private String arrivalCountryName;

    @Column(name = "arrival_latitude")
    private Double arrivalLatitude;

    @Column(name = "arrival_longitude")
    private Double arrivalLongitude;

    @Column(name = "arrival_home_link")
    private String arrivalHomeLink;

    @Column(name = "arrival_wikipedia_link")
    private String arrivalWikipediaLink;

    @Column(name = "airline_code")
    private String airlineCode;

    @Column(name = "airline_name")
    private String airlineName;

    @Column(name = "airline_alias")
    private String airlineAlias;

    @Column(name = "airline_country")
    private String airlineCountry;

    @Column(name = "airline_country_code")
    private String airlineCountryCode;

    protected TripFlightSegmentDetails() {
    }

    TripFlightSegmentDetails(
            TripSegment segment,
            AirportDetails departureAirport,
            AirportDetails arrivalAirport,
            AirlineDetails airline
    ) {
        this.segment = segment;
        assignDepartureAirport(departureAirport);
        assignArrivalAirport(arrivalAirport);
        assignAirline(airline);
    }

    String getDepartureAirportCode() {
        return departureAirportCode;
    }

    String getArrivalAirportCode() {
        return arrivalAirportCode;
    }

    String getArrivalCity() {
        return arrivalCity;
    }

    String getArrivalCountryCode() {
        return arrivalCountryCode;
    }

    String getArrivalCountryName() {
        return arrivalCountryName;
    }

    EnrichedFlightSegment toEnrichedSegment(String flightNumber, String departureDate, String departureTime) {
        return new EnrichedFlightSegment(
                flightNumber,
                departureDate,
                departureTime,
                new AirportDetails(
                        departureAirportCode,
                        departureAirportName,
                        departureCity,
                        departureCountryCode,
                        departureCountryName,
                        departureLatitude,
                        departureLongitude,
                        departureHomeLink,
                        departureWikipediaLink
                ),
                new AirportDetails(
                        arrivalAirportCode,
                        arrivalAirportName,
                        arrivalCity,
                        arrivalCountryCode,
                        arrivalCountryName,
                        arrivalLatitude,
                        arrivalLongitude,
                        arrivalHomeLink,
                        arrivalWikipediaLink
                ),
                new AirlineDetails(
                        airlineCode,
                        airlineName,
                        airlineAlias,
                        airlineCountry,
                        airlineCountryCode
                )
        );
    }

    private void assignDepartureAirport(AirportDetails airport) {
        if (airport == null) {
            return;
        }
        departureAirportCode = airport.code();
        departureAirportName = airport.name();
        departureCity = airport.city();
        departureCountryCode = airport.countryCode();
        departureCountryName = airport.countryName();
        departureLatitude = airport.latitude();
        departureLongitude = airport.longitude();
        departureHomeLink = airport.homeLink();
        departureWikipediaLink = airport.wikipediaLink();
    }

    private void assignArrivalAirport(AirportDetails airport) {
        if (airport == null) {
            return;
        }
        arrivalAirportCode = airport.code();
        arrivalAirportName = airport.name();
        arrivalCity = airport.city();
        arrivalCountryCode = airport.countryCode();
        arrivalCountryName = airport.countryName();
        arrivalLatitude = airport.latitude();
        arrivalLongitude = airport.longitude();
        arrivalHomeLink = airport.homeLink();
        arrivalWikipediaLink = airport.wikipediaLink();
    }

    private void assignAirline(AirlineDetails airline) {
        if (airline == null) {
            return;
        }
        airlineCode = airline.code();
        airlineName = airline.name();
        airlineAlias = airline.alias();
        airlineCountry = airline.country();
        airlineCountryCode = airline.countryCode();
    }

}
