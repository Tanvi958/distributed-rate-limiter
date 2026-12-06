package com.ratelimiter_service.ratelimiter_service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LuaFixedWindowLimiter {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> script;

    public LuaFixedWindowLimiter(StringRedisTemplate redis) {
        this.redis = redis;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/fixed_window.lua"));
        this.script.setResultType(Long.class);
    }

    public boolean isAllowed(String clientId, int limit, int windowSeconds) {
        Long result = redis.execute(
                script,
                List.of("fixed:" + clientId),
                String.valueOf(limit),
                String.valueOf(windowSeconds));
        return result != null && result == 1L;
    }
}
