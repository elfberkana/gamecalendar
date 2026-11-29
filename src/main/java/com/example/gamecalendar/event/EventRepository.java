package com.example.gamecalendar.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

    @Query("""
        SELECT e FROM Event e
        WHERE e.organizerId = :organizerId
          AND e.active = true
          AND e.startTime < :endTime
          AND e.endTime > :startTime
        """)
    List<Event> findOverlapping(
            @Param("organizerId") UUID organizerId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    List<Event> findByActiveTrueAndStartTimeBetweenOrderByStartTimeAsc(Instant from, Instant to);
}