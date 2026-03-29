package xyz.email2trip.server.trip;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findAllByUserEmailOrderByIdDesc(String email);

    Optional<Trip> findByIdAndUserEmail(Long id, String email);

}
