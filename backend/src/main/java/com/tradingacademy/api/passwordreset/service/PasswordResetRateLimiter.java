package com.tradingacademy.api.passwordreset.service;

import com.tradingacademy.api.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class PasswordResetRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(30);
    private static final int MAX_KEYS = 10_000;

    private final Map<String, Counter> counters = new HashMap<>();

    public synchronized void checkForgot(
            String ip,
            String emailHash
    ) {
        consume("forgot-ip:" + ip, 20);
        consume("forgot-email:" + emailHash, 5);
    }

    public synchronized void checkReset(String ip) {
        consume("reset-ip:" + ip, 30);
    }

    private void consume(String key, int limit) {
        Instant now = Instant.now();

        counters.entrySet().removeIf(
                entry -> !entry.getValue().expiresAt().isAfter(now)
        );

        Counter counter = counters.get(key);

        if (counter == null) {
            if (counters.size() >= MAX_KEYS) {
                throw new TooManyRequestsException();
            }

            counter = new Counter(0, now.plus(WINDOW));
        }

        if (counter.count() >= limit) {
            throw new TooManyRequestsException();
        }

        counters.put(
                key,
                new Counter(
                        counter.count() + 1,
                        counter.expiresAt()
                )
        );
    }

    private record Counter(int count, Instant expiresAt) {
    }
}