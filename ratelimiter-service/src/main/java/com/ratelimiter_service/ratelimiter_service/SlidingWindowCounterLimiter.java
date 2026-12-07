package com.ratelimiter_service.ratelimiter_service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SlidingWindowCounterLimiter {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> script;

    public SlidingWindowCounterLimiter(StringRedisTemplate redis) {
        this.redis = redis;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/sliding_window_counter.lua"));
        this.script.setResultType(Long.class);
    }

    public boolean isAllowed(String clientId, int limit, long windowMillis) {
        long now = System.currentTimeMillis();
        long windowIndex = now / windowMillis;
        String currentKey = "swc:" + clientId + ":" + windowIndex;
        String previousKey = "swc:" + clientId + ":" + (windowIndex - 1);

        Long result = redis.execute(
                script,
                List.of(currentKey, previousKey),
                String.valueOf(limit),
                String.valueOf(windowMillis),
                String.valueOf(now));
        return result != null && result == 1L;
    }
}
