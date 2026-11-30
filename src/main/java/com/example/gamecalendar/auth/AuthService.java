package com.example.gamecalendar.auth;

import com.example.gamecalendar.auth.dto.AuthResponse;
import com.example.gamecalendar.auth.dto.LoginRequest;
import com.example.gamecalendar.auth.dto.RegisterRequest;
import com.example.gamecalendar.common.BusinessException;
import com.example.gamecalendar.security.JwtService;
import com.example.gamecalendar.security.UserPrincipal;
import com.example.gamecalendar.user.User;
import com.example.gamecalendar.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.username())) {
            throw new BusinessException("USERNAME_TAKEN",
                    "Username already taken", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByEmail(req.email())) {
            throw new BusinessException("EMAIL_TAKEN",
                    "Email already registered", HttpStatus.CONFLICT);
        }

        User user = new User();
        user.setUsername(req.username());
        user.setEmail(req.email());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(com.example.gamecalendar.user.Role.PLAYER);
        user.setEnabled(true);
        User saved = userRepository.save(user);

        UserPrincipal principal = UserPrincipal.from(saved);
        String token = jwtService.generate(principal);

        return new AuthResponse(saved.getId(), saved.getUsername(),
                saved.getRole().name(), token);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByUsername(req.username())
                .orElseThrow(() -> new BusinessException("INVALID_CREDENTIALS",
                        "Invalid username or password", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BusinessException("INVALID_CREDENTIALS",
                    "Invalid username or password", HttpStatus.UNAUTHORIZED);
        }
        if (!user.isEnabled()) {
            throw new BusinessException("USER_DISABLED",
                    "User account is disabled", HttpStatus.FORBIDDEN);
        }

        UserPrincipal principal = UserPrincipal.from(user);
        String token = jwtService.generate(principal);

        return new AuthResponse(user.getId(), user.getUsername(),
                user.getRole().name(), token);
    }
}