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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "trip_saved_recommendation_day")
public class TripSavedRecommendationDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recommendation_id", nullable = false)
    private TripSavedRecommendation recommendation;

    @Column(nullable = false)
    private int position;

    @Column(name = "day_number", nullable = false)
    private int dayNumber;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;

    @OneToMany(mappedBy = "recommendationDay", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TripSavedRecommendationPlace> places = new ArrayList<>();

    protected TripSavedRecommendationDay() {
    }

    public TripSavedRecommendationDay(int position, RecommendationDay day) {
        this.position = position;
        this.dayNumber = day.day();
        this.title = day.title() == null ? "" : day.title();
        this.summary = day.summary() == null ? "" : day.summary();
        for (int index = 0; index < day.places().size(); index++) {
            TripSavedRecommendationPlace place = new TripSavedRecommendationPlace(index, day.places().get(index));
            place.attachToDay(this);
            places.add(place);
        }
    }

    void attachToRecommendation(TripSavedRecommendation recommendation) {
        this.recommendation = recommendation;
    }

    public List<TripSavedRecommendationPlace> getPlaces() {
        return Collections.unmodifiableList(places);
    }

    public RecommendationDay toResponse() {
        return new RecommendationDay(
                dayNumber,
                title,
                summary,
                places.stream().map(TripSavedRecommendationPlace::toResponse).toList()
        );
    }

}
