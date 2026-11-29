package com.example.gamecalendar.event;

import com.example.gamecalendar.common.BusinessException;
import com.example.gamecalendar.event.dto.CreateEventRequest;
import com.example.gamecalendar.event.dto.EventResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    @Transactional(readOnly = true)
    public List<EventResponse> findInRange(Instant from, Instant to) {
        if (from == null) from = Instant.now();
        if (to == null) to = from.plusSeconds(30L * 24 * 3600); // 30 дней по умолчанию

        if (!to.isAfter(from)) {
            throw new BusinessException("TO_MUST_BE_AFTER_FROM",
                    "'to' must be after 'from'", HttpStatus.BAD_REQUEST);
        }

        return eventRepository.findByActiveTrueAndStartTimeBetweenOrderByStartTimeAsc(from, to)
                .stream()
                .map(eventMapper::toResponse)
                .toList();
    }

    @Transactional
    public EventResponse create(CreateEventRequest req, UUID organizerId) {
        // 1. Базовая валидация времени
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BusinessException("INVALID_TIME_RANGE",
                    "End time must be after start time", HttpStatus.BAD_REQUEST);
        }

        // 2. Проверка пересечений для того же организатора
        var overlapping = eventRepository.findOverlapping(
                organizerId, req.startTime(), req.endTime());
        if (!overlapping.isEmpty()) {
            throw new BusinessException("EVENT_OVERLAP",
                    "You already have an event overlapping this time range", HttpStatus.CONFLICT);
        }

        // 3. Сохранение
        Event entity = eventMapper.toEntity(req, organizerId);
        Event saved = eventRepository.save(entity);
        return eventMapper.toResponse(saved);
    }
}