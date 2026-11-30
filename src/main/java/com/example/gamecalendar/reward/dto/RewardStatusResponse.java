package com.example.gamecalendar.reward.dto;

import java.time.Instant;
import java.time.LocalDate;

public record RewardStatusResponse(
        String rewardKey,
        String rewardType,
        int amount,
        boolean canClaim,
        LocalDate gameDate,
        Instant nextResetAt
) {}