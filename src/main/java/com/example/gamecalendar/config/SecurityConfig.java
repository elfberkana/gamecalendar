package com.example.gamecalendar.config;

import com.example.gamecalendar.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Configuration
// @EnableMethodSecurity
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(
            org.springframework.http.converter.HttpMessageNotReadableException ex, WebRequest request) {
        return ResponseEntity.badRequest().body(new ApiError(
                Instant.now(), 400, "MALFORMED_JSON", ex.getMessage(),
                request.getDescription(false).replace("uri=", ""), List.of()));
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // пересмотреть правила, есть сомнения в корректности
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                //.authorizeHttpRequests(auth -> auth
                        //.requestMatchers("/api/auth/**").permitAll()
                        //.requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        //.requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
                        //.requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                        //.requestMatchers(HttpMethod.GET, "/api/events", "/api/events/**").permitAll()
                        //.requestMatchers("/api/admin/**").hasRole("ADMIN")
                        //.anyRequest().authenticated()
                //)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                )
                .addFilterBefore(jwtFilter, org.springframework.security.web.context.SecurityContextHolderFilter.class);
        var chain = http.build();
        System.out.println(">>> SecurityFilterChain built");
        return chain;
        // return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /* @Bean
    public UserDetailsService userDetailsService() {
        // Заглушка: JWT-аутентификация выполняется фильтром, но наличие этого бина отключает UserDetailsServiceAutoConfiguration
        return username -> {
            throw new UsernameNotFoundException("JWT-only authentication");
        };
    } */
}
