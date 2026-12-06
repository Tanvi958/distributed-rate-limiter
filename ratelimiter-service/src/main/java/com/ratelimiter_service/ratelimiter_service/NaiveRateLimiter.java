package com.ratelimiter_service.ratelimiter_service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class NaiveRateLimiter {

    private final StringRedisTemplate redis;

    public NaiveRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean isAllowed(String clientId, int limit, int windowSeconds) {
        String key = "naive:" + clientId;

        String value = redis.opsForValue().get(key); // 1. READ
        int count = (value == null) ? 0 : Integer.parseInt(value);

        if (count >= limit) { // 2. CHECK
            return false;
        }

        redis.opsForValue().set(key, String.valueOf(count + 1),
                Duration.ofSeconds(windowSeconds)); // 3. WRITE
        return true;
    }
}
