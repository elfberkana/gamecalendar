package com.example.gamecalendar.reward;

import com.example.gamecalendar.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "daily_reward_configs")
public class DailyRewardConfig extends BaseEntity {

    @Column(name = "reward_key", nullable = false, unique = true, length = 64)
    private String rewardKey;

    @Column(name = "reward_type", nullable = false, length = 32)
    private String rewardType;

    @Column(nullable = false)
    private int amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_type", nullable = false, length = 16)
    private ScheduleType scheduleType;

    @Column(name = "cron_expr", length = 64)
    private String cronExpr;

    @Column(name = "reset_timezone", nullable = false, length = 64)
    private String resetTimezone;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
