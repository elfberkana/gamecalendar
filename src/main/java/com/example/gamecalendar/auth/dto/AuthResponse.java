package com.example.gamecalendar.auth.dto;

import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String username,
        String role,
        String token
) {}