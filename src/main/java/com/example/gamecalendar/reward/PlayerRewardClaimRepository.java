package com.example.gamecalendar.reward;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.UUID;

public interface PlayerRewardClaimRepository extends JpaRepository<PlayerRewardClaim, UUID> {
    boolean existsByPlayerIdAndRewardConfigIdAndClaimDate(
            UUID playerId, UUID rewardConfigId, LocalDate claimDate);
}
