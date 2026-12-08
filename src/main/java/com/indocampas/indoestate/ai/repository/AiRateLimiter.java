package com.indocampas.indoestate.ai.repository;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.ai.config.AiProperties;

@Component
public class AiRateLimiter {

    private static final long MINUTE = 60_000L;
    private static final long DAY = 24L * 60 * MINUTE;

    private final AiProperties properties;
    private final LongSupplier clock;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Autowired
    public AiRateLimiter(AiProperties properties) {
        this(properties, System::currentTimeMillis);
    }

    public AiRateLimiter(AiProperties properties, LongSupplier clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void check(String userId) {
        long now = clock.getAsLong();
        Deque<Long> window = hits.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() >= DAY) {
                window.pollFirst();
            }
            long lastMinute = window.stream().filter(t -> now - t < MINUTE).count();
            if (lastMinute >= properties.getRateLimitPerMinute()) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "You are sending messages too quickly. Please wait a minute and try again.");
            }
            if (window.size() >= properties.getRateLimitPerDay()) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "You have reached today's assistant limit. Please try again tomorrow.");
            }
            window.addLast(now);
        }
        if (hits.size() > 20_000) {
            hits.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || now - e.getValue().peekLast() >= DAY;
                }
            });
        }
    }
}
