package com.example.gamecalendar.reward.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ClaimResponse(
        UUID claimId,
        String rewardKey,
        String rewardType,
        int amount,
        LocalDate gameDate,
        Instant claimedAt
) {}