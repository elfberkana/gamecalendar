package com.example.gamecalendar.reward;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "player_reward_claims")
public class PlayerRewardClaim {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "player_id", nullable = false)
    private UUID playerId;

    @Column(name = "reward_config_id", nullable = false)
    private UUID rewardConfigId;

    @Column(name = "claim_date", nullable = false)
    private LocalDate claimDate;

    @Column(name = "claimed_at", nullable = false)
    private Instant claimedAt = Instant.now();
}
