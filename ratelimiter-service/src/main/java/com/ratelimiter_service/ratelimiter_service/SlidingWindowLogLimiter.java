package com.ratelimiter_service.ratelimiter_service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SlidingWindowLogLimiter {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> script;

    public SlidingWindowLogLimiter(StringRedisTemplate redis) {
        this.redis = redis;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/sliding_window_log.lua"));
        this.script.setResultType(Long.class);
    }

    public boolean isAllowed(String clientId, int limit, long windowMillis) {
        Long result = redis.execute(
                script,
                List.of("swlog:" + clientId),
                String.valueOf(limit),
                String.valueOf(windowMillis),
                String.valueOf(System.currentTimeMillis()),
                UUID.randomUUID().toString());
        return result != null && result == 1L;
    }
}
