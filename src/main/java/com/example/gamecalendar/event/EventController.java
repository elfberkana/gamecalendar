package com.example.gamecalendar.event;

import com.example.gamecalendar.event.dto.CreateEventRequest;
import com.example.gamecalendar.event.dto.EventResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping
    public List<EventResponse> list(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return eventService.findInRange(from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(
            @Valid @RequestBody CreateEventRequest request,
            @AuthenticationPrincipal UserDetails principal) {
        // На этапе 2 organizerId берём из JWT (subject = username),
        // но пока UserRepository не используется для поиска, временно
        // можно передавать фиктивный UUID или извлекать из токена позже.
        // Для корректной работы нужен AuthController (следующий шаг).
        UUID organizerId = resolveOrganizerId(principal);
        return eventService.create(request, organizerId);
    }

    private UUID resolveOrganizerId(UserDetails principal) {
        // Временная заглушка: реальный ID будет из UserPrincipal после AuthController.
        // Пока используем стабильный UUID на основе username, чтобы проверка пересечений работала.
        if (principal == null) {
            throw new IllegalStateException("Authenticated user required");
        }
        return UUID.nameUUIDFromBytes(principal.getUsername().getBytes());
    }
}