package com.project.warehouse.identity.application;

import com.project.warehouse.shared.exception.TooManyRequestsException;
import com.project.warehouse.admin.time.application.TimeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginRateLimiter {

    private final Map<String, LoginAttempt> attempts = new ConcurrentHashMap<>();
    private final TimeService timeService;
    private final int maxAttempts;
    private final Duration window;

    public LoginRateLimiter(TimeService timeService,
                            @Value("${warehouse.security.login-rate-limit.max-attempts:5}") int maxAttempts,
                            @Value("${warehouse.security.login-rate-limit.window-minutes:5}") long windowMinutes) {
        this.timeService = timeService;
        this.maxAttempts = Math.max(maxAttempts, 1);
        this.window = Duration.ofMinutes(Math.max(windowMinutes, 1));
    }

    public void checkAllowed(String username) {
        LoginAttempt attempt = attempts.get(normalize(username));
        if (attempt == null) {
            return;
        }

        LocalDateTime now = timeService.nowDateTime();
        if (isExpired(attempt, now)) {
            attempts.remove(normalize(username));
            return;
        }

        if (attempt.count() >= maxAttempts) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again later.");
        }
    }

    public void recordFailure(String username) {
        String key = normalize(username);
        LocalDateTime now = timeService.nowDateTime();
        attempts.compute(key, (ignored, current) -> {
            if (current == null || isExpired(current, now)) {
                return new LoginAttempt(1, now);
            }
            return new LoginAttempt(current.count() + 1, current.firstAttemptAt());
        });
    }

    public void recordSuccess(String username) {
        attempts.remove(normalize(username));
    }

    private boolean isExpired(LoginAttempt attempt, LocalDateTime now) {
        return attempt.firstAttemptAt().plus(window).isBefore(now);
    }

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private record LoginAttempt(int count, LocalDateTime firstAttemptAt) {}
}
