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
    private final DefaultRedisScript<Long> redisTimeScript;

    public TokenBucketLimiter(StringRedisTemplate redis) {
        this.redis = redis;

        this.script = new DefaultRedisScript<>();
        this.script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.script.setResultType(Long.class);

        this.redisTimeScript = new DefaultRedisScript<>();
        this.redisTimeScript.setLocation(new ClassPathResource("scripts/token_bucket_redis_time.lua"));
        this.redisTimeScript.setResultType(Long.class);
    }

    public boolean isAllowed(String clientId, int capacity, double refillPerSecond) {
        return isAllowedAt(clientId, capacity, refillPerSecond, System.currentTimeMillis());
    }

    public boolean isAllowedAt(String clientId, int capacity, double refillPerSecond, long nowMillis) {
        Long result = redis.execute(
                script,
                List.of("bucket:" + clientId),
                String.valueOf(capacity),
                String.valueOf(refillPerSecond),
                String.valueOf(nowMillis));
        return result != null && result == 1L;
    }

    public boolean isAllowedRedisClock(String clientId, int capacity, double refillPerSecond) {
        Long result = redis.execute(
                redisTimeScript,
                List.of("bucketrt:" + clientId),
                String.valueOf(capacity),
                String.valueOf(refillPerSecond));
        return result != null && result == 1L;
    }
}