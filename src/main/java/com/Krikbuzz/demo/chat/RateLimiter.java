package com.Krikbuzz.demo.chat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {
    private final Map<Long, Deque<Long>> sent = new ConcurrentHashMap<>();

    public boolean allow(long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> times = sent.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() >= 10_000) times.pollFirst();
            if (times.size() >= 5) return false;
            times.addLast(now);
            return true;
        }
    }
}