package com.example.gamecalendar.reward;

import com.example.gamecalendar.reward.dto.ClaimResponse;
import com.example.gamecalendar.reward.dto.RewardStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardService rewardService;

    @GetMapping("/status")
    public List<RewardStatusResponse> status(@AuthenticationPrincipal UserDetails principal) {
        UUID playerId = resolvePlayerId(principal);
        return rewardService.statusFor(playerId);
    }

    @PostMapping("/{rewardKey}/claim")
    public ClaimResponse claim(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable String rewardKey) {
        UUID playerId = resolvePlayerId(principal);
        return rewardService.claim(playerId, rewardKey);
    }

    private UUID resolvePlayerId(UserDetails principal) {
        if (principal == null) {
            throw new IllegalStateException("Authenticated user required");
        }
        // Временная заглушка, как и в EventController.
        // После AuthController замените на ((UserPrincipal) principal).getId().
        return UUID.nameUUIDFromBytes(principal.getUsername().getBytes());
    }
}