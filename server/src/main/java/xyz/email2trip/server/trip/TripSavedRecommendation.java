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
import xyz.email2trip.api.RecommendationDay;
import xyz.email2trip.api.TripRecommendationResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "trip_saved_recommendation")
public class TripSavedRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private int days;

    @OneToMany(mappedBy = "recommendation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TripSavedRecommendationDay> itineraryDays = new ArrayList<>();

    protected TripSavedRecommendation() {
    }

    public TripSavedRecommendation(String city, String country, int days) {
        this.city = city;
        this.country = country;
        this.days = days;
    }

    void attachToTrip(Trip trip) {
        this.trip = trip;
    }

    public String getCity() {
        return city;
    }

    public String getCountry() {
        return country;
    }

    public boolean sameDestination(String city, String country) {
        return this.city.equals(city) && this.country.equals(country);
    }

    public void replaceItinerary(List<RecommendationDay> days) {
        itineraryDays.clear();
        for (int index = 0; index < days.size(); index++) {
            TripSavedRecommendationDay recommendationDay = new TripSavedRecommendationDay(index, days.get(index));
            recommendationDay.attachToRecommendation(this);
            itineraryDays.add(recommendationDay);
        }
        this.days = days.size();
    }

    public List<TripSavedRecommendationDay> getItineraryDays() {
        return Collections.unmodifiableList(itineraryDays);
    }

    public TripRecommendationResponse toResponse() {
        return new TripRecommendationResponse(
                city,
                country,
                days,
                itineraryDays.stream().map(TripSavedRecommendationDay::toResponse).toList()
        );
    }

}
