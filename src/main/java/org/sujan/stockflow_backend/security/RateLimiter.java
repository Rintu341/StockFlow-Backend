package org.sujan.stockflow_backend.security;

import org.springframework.stereotype.Component;
import org.sujan.stockflow_backend.exception.RateLimitExceededException;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple "at most N per time window" counter, kept in memory.
 * Good for one server. With several servers, or after a restart, the counts are not shared:
 * move this to Redis (for example Bucket4j) before running more than one instance.
 */
@Component
public class RateLimiter {

    private static final int PURGE_THRESHOLD = 10_000;

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    /** true = allowed (and counted), false = limit reached */
    public boolean tryAcquire(String key, int max, Duration window) {
        long now = System.currentTimeMillis();
        long cutoff = now - window.toMillis();

        Deque<Long> queue = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst() < cutoff) {
                queue.pollFirst();
            }
            allowed = queue.size() < max;
            if (allowed) {
                queue.addLast(now);
            }
        }
        purgeIfLarge(now);
        return allowed;
    }

    public void requireAllowed(String key, int max, Duration window) {
        if (!tryAcquire(key, max, window)) {
            throw new RateLimitExceededException();
        }
    }

    // Stops the map growing forever if someone sends millions of different keys
    private void purgeIfLarge(long now) {
        if (hits.size() < PURGE_THRESHOLD) return;
        long cutoff = now - Duration.ofHours(24).toMillis();
        hits.entrySet().removeIf(entry -> {
            synchronized (entry.getValue()) {
                Long last = entry.getValue().peekLast();
                return last == null || last < cutoff;
            }
        });
    }
}
