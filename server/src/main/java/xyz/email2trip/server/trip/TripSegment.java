package xyz.email2trip.server.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import xyz.email2trip.api.AirlineDetails;
import xyz.email2trip.api.AirportDetails;
import xyz.email2trip.api.EnrichedFlightSegment;
import xyz.email2trip.api.EnrichedTrainSegment;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.TrainExtractionResult;

@Entity
@Table(name = "trip_segment")
public class TripSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(nullable = false)
    private int position;

    @Column(name = "flight_number")
    private String flightNumber;

    @Column(name = "departure_date")
    private String departureDate;

    @Column(name = "departure_time")
    private String departureTime;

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

    @Column(name = "origin_station")
    private String originStation;

    @Column(name = "origin_latitude")
    private Double originLatitude;

    @Column(name = "origin_longitude")
    private Double originLongitude;

    @Column(name = "origin_city")
    private String originCity;

    @Column(name = "origin_country_code")
    private String originCountryCode;

    @Column(name = "origin_country_name")
    private String originCountryName;

    @Column(name = "destination_station")
    private String destinationStation;

    @Column(name = "destination_latitude")
    private Double destinationLatitude;

    @Column(name = "destination_longitude")
    private Double destinationLongitude;

    @Column(name = "destination_city")
    private String destinationCity;

    @Column(name = "destination_country_code")
    private String destinationCountryCode;

    @Column(name = "destination_country_name")
    private String destinationCountryName;

    protected TripSegment() {
    }

    public TripSegment(int position, EnrichedFlightSegment segment) {
        this.position = position;
        this.flightNumber = segment.flightNumber();
        this.departureDate = segment.departureDate();
        this.departureTime = segment.departureTime();
        assignDepartureAirport(segment.departureAirport());
        assignArrivalAirport(segment.arrivalAirport());
        assignAirline(segment.airline());
    }

    public TripSegment(int position, EnrichedTrainSegment segment) {
        this.position = position;
        this.flightNumber = segment.trainNumber();
        this.departureDate = segment.departureDate();
        this.departureTime = segment.departureTime();
        this.originStation = segment.originStation();
        this.originLatitude = segment.originLatitude();
        this.originLongitude = segment.originLongitude();
        this.originCity = segment.originCity();
        this.originCountryCode = segment.originCountryCode();
        this.originCountryName = segment.originCountryName();
        this.destinationStation = segment.destinationStation();
        this.destinationLatitude = segment.destinationLatitude();
        this.destinationLongitude = segment.destinationLongitude();
        this.destinationCity = segment.destinationCity();
        this.destinationCountryCode = segment.destinationCountryCode();
        this.destinationCountryName = segment.destinationCountryName();
    }

    void attachToTrip(Trip trip) {
        this.trip = trip;
    }

    public String getArrivalCity() {
        return arrivalCity == null ? destinationCity : arrivalCity;
    }

    public String getArrivalCountryName() {
        return arrivalCountryName == null ? destinationCountryName : arrivalCountryName;
    }

    public String getArrivalCountryCode() {
        return arrivalCountryCode == null ? destinationCountryCode : arrivalCountryCode;
    }

    public String getDepartureDate() {
        return departureDate;
    }

    public FlightExtractionResult.FlightSegment toExtractionSegment() {
        return new FlightExtractionResult.FlightSegment(
                flightNumber,
                departureAirportCode,
                arrivalAirportCode,
                departureDate,
                departureTime
        );
    }

    public TrainExtractionResult.TrainSegment toTrainExtractionSegment() {
        return new TrainExtractionResult.TrainSegment(
                flightNumber,
                originStation,
                destinationStation,
                departureDate,
                departureTime,
                null,
                null
        );
    }

    public EnrichedFlightSegment toEnrichedSegment() {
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

    public EnrichedTrainSegment toEnrichedTrainSegment() {
        return new EnrichedTrainSegment(
                flightNumber,
                originStation,
                originLatitude,
                originLongitude,
                originCity,
                originCountryCode,
                originCountryName,
                destinationStation,
                destinationLatitude,
                destinationLongitude,
                destinationCity,
                destinationCountryCode,
                destinationCountryName,
                departureDate,
                departureTime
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
