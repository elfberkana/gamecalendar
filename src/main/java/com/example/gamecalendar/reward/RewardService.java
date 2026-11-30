package com.example.gamecalendar.reward;

import com.example.gamecalendar.common.BusinessException;
import com.example.gamecalendar.reward.dto.ClaimResponse;
import com.example.gamecalendar.reward.dto.RewardStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RewardService {

    private final DailyRewardConfigRepository configRepository;
    private final PlayerRewardClaimRepository claimRepository;
    private final GameDateService gameDateService;

    @Transactional(readOnly = true)
    public List<RewardStatusResponse> statusFor(UUID playerId) {
        Instant now = Instant.now();
        LocalDate gameDate = gameDateService.gameDate(now);
        Instant nextReset = gameDateService.nextResetAt(now);

        Set<UUID> claimedConfigIds = claimRepository
                .findByPlayerIdAndClaimDate(playerId, gameDate)
                .stream()
                .map(PlayerRewardClaim::getRewardConfigId)
                .collect(Collectors.toSet());

        return configRepository.findByActiveTrue().stream()
                .map(cfg -> new RewardStatusResponse(
                        cfg.getRewardKey(),
                        cfg.getRewardType(),
                        cfg.getAmount(),
                        !claimedConfigIds.contains(cfg.getId()),
                        gameDate,
                        nextReset
                ))
                .toList();
    }

    @Transactional
    public ClaimResponse claim(UUID playerId, String rewardKey) {
        Instant now = Instant.now();
        LocalDate gameDate = gameDateService.gameDate(now);

        DailyRewardConfig cfg = configRepository.findByRewardKeyAndActiveTrue(rewardKey)
                .orElseThrow(() -> new BusinessException(
                        "REWARD_NOT_FOUND",
                        "Reward not found or inactive: " + rewardKey,
                        HttpStatus.NOT_FOUND));

        // Проверка «уже получал» — быстрая, но не атомарная.
        // Финальная защита — UNIQUE-индекс в БД (см. ниже).
        if (claimRepository.existsByPlayerIdAndRewardConfigIdAndClaimDate(
                playerId, cfg.getId(), gameDate)) {
            throw new BusinessException(
                    "ALREADY_CLAIMED",
                    "Reward already claimed for this game date",
                    HttpStatus.CONFLICT);
        }

        PlayerRewardClaim claim = new PlayerRewardClaim();
        claim.setPlayerId(playerId);
        claim.setRewardConfigId(cfg.getId());
        claim.setClaimDate(gameDate);
        claim.setClaimedAt(now);

        try {
            PlayerRewardClaim saved = claimRepository.saveAndFlush(claim);
            // Здесь в будущем — начисление награды (валюта, предмет).
            // На этапе 3 только фиксируем факт клейма.
            return new ClaimResponse(
                    saved.getId(),
                    cfg.getRewardKey(),
                    cfg.getRewardType(),
                    cfg.getAmount(),
                    gameDate,
                    saved.getClaimedAt()
            );
        } catch (DataIntegrityViolationException ex) {
            // Гонка: два параллельных запроса прошли проверку exists, но UNIQUE-индекс
            // отклонил второй INSERT. Возвращаем 409, как и при обычном повторе.
            throw new BusinessException(
                    "ALREADY_CLAIMED",
                    "Reward already claimed for this game date",
                    HttpStatus.CONFLICT);
        }
    }
}