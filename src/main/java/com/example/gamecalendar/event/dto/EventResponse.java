package com.example.gamecalendar.event.dto;

import com.example.gamecalendar.event.EventType;

import java.time.Instant;
import java.util.UUID;

public record EventResponse(
        UUID id,
        String title,
        String description,
        Instant startTime,
        Instant endTime,
        String timezone,
        UUID organizerId,
        EventType eventType,
        boolean active
) {}