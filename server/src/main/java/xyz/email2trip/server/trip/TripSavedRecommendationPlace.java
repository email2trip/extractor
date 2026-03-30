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
import xyz.email2trip.api.RecommendationPlace;

@Entity
@Table(name = "trip_saved_recommendation_place")
public class TripSavedRecommendationPlace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recommendation_day_id", nullable = false)
    private TripSavedRecommendationDay recommendationDay;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String category;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    protected TripSavedRecommendationPlace() {
    }

    public TripSavedRecommendationPlace(int position, RecommendationPlace place) {
        this.position = position;
        this.name = place.name();
        this.description = place.description();
        this.category = place.category();
        this.latitude = place.latitude();
        this.longitude = place.longitude();
    }

    void attachToDay(TripSavedRecommendationDay recommendationDay) {
        this.recommendationDay = recommendationDay;
    }

    public RecommendationPlace toResponse() {
        return new RecommendationPlace(name, description, category, latitude, longitude);
    }

}
