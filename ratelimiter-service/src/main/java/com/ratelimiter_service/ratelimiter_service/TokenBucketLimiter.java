package com.ratelimiter_service.ratelimiter_service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TokenBucketLimiter {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> script;

    public TokenBucketLimiter(StringRedisTemplate redis) {
        this.redis = redis;
        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.script.setResultType(Long.class);
    }

    public boolean isAllowed(String clientId, int capacity, double refillPerSecond) {
        Long result = redis.execute(
                script,
                List.of("bucket:" + clientId),
                String.valueOf(capacity),
                String.valueOf(refillPerSecond),
                String.valueOf(System.currentTimeMillis()));
        return result != null && result == 1L;
    }
}
