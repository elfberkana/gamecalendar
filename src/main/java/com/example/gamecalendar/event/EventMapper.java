package com.example.gamecalendar.event;

import com.example.gamecalendar.event.dto.EventResponse;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    public EventResponse toResponse(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getStartTime(),
                event.getEndTime(),
                event.getTimezone(),
                event.getOrganizerId(),
                event.getEventType(),
                event.isActive()
        );
    }

    public Event toEntity(com.example.gamecalendar.event.dto.CreateEventRequest req, java.util.UUID organizerId) {
        Event e = new Event();
        e.setTitle(req.title());
        e.setDescription(req.description());
        e.setStartTime(req.startTime());
        e.setEndTime(req.endTime());
        e.setTimezone(req.timezone());
        e.setOrganizerId(organizerId);
        e.setEventType(req.eventType());
        e.setActive(true);
        return e;
    }
}