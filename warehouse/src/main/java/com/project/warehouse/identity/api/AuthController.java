package com.project.warehouse.identity.api;

import com.project.warehouse.identity.dto.AuthRequest;
import com.project.warehouse.identity.dto.AuthResponse;
import com.project.warehouse.identity.dto.AuthResult;
import com.project.warehouse.identity.dto.CurrentUserResponse;
import com.project.warehouse.identity.dto.RegisterRequest;
import com.project.warehouse.identity.application.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import com.project.warehouse.shared.security.SecurityExpressions;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "warehouse_refresh_token";

    private final AuthService authService;
    private final long refreshExpirationDays;
    private final boolean refreshCookieSecure;
    private final String refreshCookieSameSite;

    public AuthController(AuthService authService,
                          @Value("${warehouse.jwt.refresh-expiration-days:7}") long refreshExpirationDays,
                          @Value("${warehouse.jwt.refresh-cookie.secure:false}") boolean refreshCookieSecure,
                          @Value("${warehouse.jwt.refresh-cookie.same-site:Lax}") String refreshCookieSameSite) {
        this.authService = authService;
        this.refreshExpirationDays = refreshExpirationDays;
        this.refreshCookieSecure = refreshCookieSecure;
        this.refreshCookieSameSite = refreshCookieSameSite;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResult result = authService.register(request);
        return withRefreshCookie(result);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        AuthResult result = authService.login(request);
        return withRefreshCookie(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        AuthResult result = authService.refresh(refreshToken);
        return withRefreshCookie(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            try {
                authService.logout(refreshToken);
            } catch (RuntimeException ignored) {
                // Logout should clear the browser cookie even if the server-side token is already invalid.
            }
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .build();
    }

    @GetMapping("/me")
    @PreAuthorize(SecurityExpressions.AUTHENTICATED)
    public CurrentUserResponse me(Authentication authentication) {
        return authService.me(authentication);
    }

    private ResponseEntity<AuthResponse> withRefreshCookie(AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(result.refreshToken()).toString())
                .body(result.toResponse());
    }

    private ResponseCookie refreshCookie(String refreshToken) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/api/auth")
                .maxAge(Duration.ofDays(refreshExpirationDays))
                .build();
    }

    private ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}