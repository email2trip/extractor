package xyz.email2trip.server.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import xyz.email2trip.api.EnrichedTrainSegment;

@Entity
@Table(name = "trip_train_segment_details")
public class TripTrainSegmentDetails {

    @Id
    @Column(name = "segment_id")
    private Long segmentId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "segment_id")
    private TripSegment segment;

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

    protected TripTrainSegmentDetails() {
    }

    TripTrainSegmentDetails(TripSegment segment, EnrichedTrainSegment trainSegment) {
        this.segment = segment;
        this.originStation = trainSegment.originStation();
        this.originLatitude = trainSegment.originLatitude();
        this.originLongitude = trainSegment.originLongitude();
        this.originCity = trainSegment.originCity();
        this.originCountryCode = trainSegment.originCountryCode();
        this.originCountryName = trainSegment.originCountryName();
        this.destinationStation = trainSegment.destinationStation();
        this.destinationLatitude = trainSegment.destinationLatitude();
        this.destinationLongitude = trainSegment.destinationLongitude();
        this.destinationCity = trainSegment.destinationCity();
        this.destinationCountryCode = trainSegment.destinationCountryCode();
        this.destinationCountryName = trainSegment.destinationCountryName();
    }

    String getOriginStation() {
        return originStation;
    }

    String getDestinationStation() {
        return destinationStation;
    }

    String getDestinationCity() {
        return destinationCity;
    }

    String getDestinationCountryCode() {
        return destinationCountryCode;
    }

    String getDestinationCountryName() {
        return destinationCountryName;
    }

    EnrichedTrainSegment toEnrichedSegment(String trainNumber, String departureDate, String departureTime) {
        return new EnrichedTrainSegment(
                trainNumber,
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

}
