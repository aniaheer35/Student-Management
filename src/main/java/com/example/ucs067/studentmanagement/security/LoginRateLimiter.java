package com.example.ucs067.studentmanagement.security;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

import org.springframework.stereotype.Component;

/**
 * Simple sliding-window brute-force limiter for login attempts.
 * Blocks after MAX_ATTEMPTS failed logins within WINDOW_SECONDS.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_SECONDS = 300;

    private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Deque<Instant> queue = attempts.get(key);
        if (queue == null) {
            return false;
        }
        pruneOldAttempts(queue);
        return queue.size() >= MAX_ATTEMPTS;
    }

    public void recordFailure(String key) {
        Deque<Instant> queue = attempts.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        pruneOldAttempts(queue);
        queue.addLast(Instant.now());
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private void pruneOldAttempts(Deque<Instant> queue) {
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
            queue.pollFirst();
        }
    }
}
