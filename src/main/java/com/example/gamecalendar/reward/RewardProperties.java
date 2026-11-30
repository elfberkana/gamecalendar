package com.example.gamecalendar.reward;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.reward")
public record RewardProperties(
        String resetTimezone,
        int resetHour
) {}