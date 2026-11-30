package com.example.gamecalendar.reward;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class GameDateService {

    private final ZoneId resetZone;
    private final int resetHour;

    public GameDateService(RewardProperties props) {
        this.resetZone = ZoneId.of(props.resetTimezone());
        this.resetHour = props.resetHour();
    }

    /**
     * Возвращает «игровую дату» для момента now:
     * если локальное время в resetZone < resetHour, это ещё вчерашний игровой день.
     */
    public LocalDate gameDate(Instant now) {
        var local = now.atZone(resetZone);
        if (local.getHour() < resetHour) {
            return local.toLocalDate().minusDays(1);
        }
        return local.toLocalDate();
    }

    /** Момент следующего сброса после now. */
    public Instant nextResetAt(Instant now) {
        var local = now.atZone(resetZone);
        var todayReset = local.toLocalDate().atTime(resetHour, 0).atZone(resetZone);
        if (!local.isBefore(todayReset)) {
            return todayReset.plusDays(1).toInstant();
        }
        return todayReset.toInstant();
    }

    public ZoneId resetZone() {
        return resetZone;
    }
}