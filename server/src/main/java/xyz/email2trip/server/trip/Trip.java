package xyz.email2trip.server.trip;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import xyz.email2trip.server.security.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "trip")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String name;

    @Column(name = "trip_type", nullable = false)
    private String tripType;

    private String passenger;

    private String pnr;

    @Column(name = "start_date")
    private String startDate;

    @Column(name = "end_date")
    private String endDate;

    @Column(name = "final_destination_city")
    private String finalDestinationCity;

    @Column(name = "final_destination_country")
    private String finalDestinationCountry;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TripSegment> segments = new ArrayList<>();

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("city ASC")
    private List<TripSavedRecommendation> savedRecommendations = new ArrayList<>();

    protected Trip() {
    }

    public Trip(
            User user,
            String tripType,
            String name,
            String passenger,
            String pnr,
            String startDate,
            String endDate,
            String finalDestinationCity,
            String finalDestinationCountry
    ) {
        this.user = user;
        this.tripType = tripType;
        this.name = name;
        this.passenger = passenger;
        this.pnr = pnr;
        this.startDate = startDate;
        this.endDate = endDate;
        this.finalDestinationCity = finalDestinationCity;
        this.finalDestinationCountry = finalDestinationCountry;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getName() {
        return name;
    }

    public String getTripType() {
        return tripType;
    }

    public void rename(String updatedName) {
        if (updatedName == null || updatedName.isBlank()) {
            throw new IllegalArgumentException("Trip name is required.");
        }
        String normalizedName = updatedName.trim();
        if (normalizedName.length() > 255) {
            throw new IllegalArgumentException("Trip name is too long.");
        }
        this.name = normalizedName;
    }

    public String getPassenger() {
        return passenger;
    }

    public String getPnr() {
        return pnr;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getFinalDestinationCity() {
        return finalDestinationCity;
    }

    public String getFinalDestinationCountry() {
        return finalDestinationCountry;
    }

    public List<TripSegment> getSegments() {
        return Collections.unmodifiableList(segments);
    }

    public List<TripSavedRecommendation> getSavedRecommendations() {
        return Collections.unmodifiableList(savedRecommendations);
    }

    public void addSegment(TripSegment segment) {
        segments.add(segment);
        segment.attachToTrip(this);
    }

    public Optional<TripSavedRecommendation> findSavedRecommendation(String city, String country) {
        return savedRecommendations.stream()
                .filter(existing -> existing.sameDestination(city, country))
                .findFirst();
    }

    public void addSavedRecommendation(TripSavedRecommendation recommendation) {
        recommendation.attachToTrip(this);
        savedRecommendations.add(recommendation);
    }

}
