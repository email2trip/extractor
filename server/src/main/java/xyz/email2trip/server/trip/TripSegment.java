package xyz.email2trip.server.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import xyz.email2trip.api.EnrichedFlightSegment;
import xyz.email2trip.api.EnrichedTrainSegment;
import xyz.email2trip.model.FlightExtractionResult;
import xyz.email2trip.model.TrainExtractionResult;

import java.time.LocalDate;
import java.time.LocalTime;

import static jakarta.persistence.CascadeType.ALL;
import static xyz.email2trip.server.trip.TripTemporalValues.format;
import static xyz.email2trip.server.trip.TripTemporalValues.parseDate;
import static xyz.email2trip.server.trip.TripTemporalValues.parseTime;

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

    @Column(name = "service_number")
    private String serviceNumber;

    @Column(name = "departure_date")
    private LocalDate departureDate;

    @Column(name = "departure_time")
    private LocalTime departureTime;

    @OneToOne(mappedBy = "segment", cascade = ALL, orphanRemoval = true)
    private TripFlightSegmentDetails flightDetails;

    @OneToOne(mappedBy = "segment", cascade = ALL, orphanRemoval = true)
    private TripTrainSegmentDetails trainDetails;

    protected TripSegment() {
    }

    public TripSegment(int position, EnrichedFlightSegment segment) {
        this.position = position;
        this.serviceNumber = segment.flightNumber();
        this.departureDate = parseDate(segment.departureDate());
        this.departureTime = parseTime(segment.departureTime());
        this.flightDetails = new TripFlightSegmentDetails(this, segment.departureAirport(), segment.arrivalAirport(), segment.airline());
    }

    public TripSegment(int position, EnrichedTrainSegment segment) {
        this.position = position;
        this.serviceNumber = segment.trainNumber();
        this.departureDate = parseDate(segment.departureDate());
        this.departureTime = parseTime(segment.departureTime());
        this.trainDetails = new TripTrainSegmentDetails(this, segment);
    }

    void attachToTrip(Trip trip) {
        this.trip = trip;
    }

    public String getArrivalCity() {
        if (flightDetails != null) {
            return flightDetails.getArrivalCity();
        }
        return trainDetails == null ? null : trainDetails.getDestinationCity();
    }

    public String getArrivalCountryName() {
        if (flightDetails != null) {
            return flightDetails.getArrivalCountryName();
        }
        return trainDetails == null ? null : trainDetails.getDestinationCountryName();
    }

    public String getArrivalCountryCode() {
        if (flightDetails != null) {
            return flightDetails.getArrivalCountryCode();
        }
        return trainDetails == null ? null : trainDetails.getDestinationCountryCode();
    }

    public String getDepartureDate() {
        return format(departureDate);
    }

    public FlightExtractionResult.FlightSegment toExtractionSegment() {
        return new FlightExtractionResult.FlightSegment(
                serviceNumber,
                flightDetails == null ? null : flightDetails.getDepartureAirportCode(),
                flightDetails == null ? null : flightDetails.getArrivalAirportCode(),
                format(departureDate),
                format(departureTime)
        );
    }

    public TrainExtractionResult.TrainSegment toTrainExtractionSegment() {
        return new TrainExtractionResult.TrainSegment(
                serviceNumber,
                trainDetails == null ? null : trainDetails.getOriginStation(),
                trainDetails == null ? null : trainDetails.getDestinationStation(),
                format(departureDate),
                format(departureTime)
        );
    }

    public EnrichedFlightSegment toEnrichedSegment() {
        if (flightDetails == null) {
            throw new IllegalStateException("Cannot convert to enriched flight segment: flightDetails is null");
        }
        return flightDetails.toEnrichedSegment(serviceNumber, format(departureDate), format(departureTime));
    }

    public EnrichedTrainSegment toEnrichedTrainSegment() {
        if (trainDetails == null) {
            throw new IllegalStateException("Cannot convert to enriched train segment: trainDetails is null");
        }
        return trainDetails.toEnrichedSegment(serviceNumber, format(departureDate), format(departureTime));
    }

}
