package com.ratelimiter_service.ratelimiter_service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@SuppressWarnings("rawtypes")
public class RateLimitEngine {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<List> fixedScript = script("scripts/fixed_window_detail.lua");
    private final DefaultRedisScript<List> bucketScript = script("scripts/token_bucket_detail.lua");
    private final DefaultRedisScript<List> logScript = script("scripts/sliding_log_detail.lua");
    private final DefaultRedisScript<List> counterScript = script("scripts/sliding_counter_detail.lua");

    public RateLimitEngine(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private static DefaultRedisScript<List> script(String path) {
        DefaultRedisScript<List> s = new DefaultRedisScript<>();
        s.setLocation(new ClassPathResource(path));
        s.setResultType(List.class);
        return s;
    }

    public LimitDecision fixedWindow(String clientId, int limit, long windowMs) {
        return run(fixedScript, List.of("rl:fw:" + clientId),
                String.valueOf(limit), String.valueOf(windowMs));
    }

    public LimitDecision tokenBucket(String clientId, int capacity, double refillPerSecond) {
        return run(bucketScript, List.of("rl:tb:" + clientId),
                String.valueOf(capacity), String.valueOf(refillPerSecond));
    }

    public LimitDecision slidingLog(String clientId, int limit, long windowMs) {
        return run(logScript, List.of("rl:log:" + clientId),
                String.valueOf(limit), String.valueOf(windowMs), UUID.randomUUID().toString());
    }

    public LimitDecision slidingCounter(String clientId, int limit, long windowMs) {
        return run(counterScript, List.of("rl:swc:" + clientId),
                String.valueOf(limit), String.valueOf(windowMs));
    }

    private LimitDecision run(DefaultRedisScript<List> script, List<String> keys, Object... args) {
        List<?> r = redis.execute(script, keys, args);
        if (r == null || r.size() < 3) {
            throw new IllegalStateException("Unexpected script reply: " + r);
        }
        return new LimitDecision(
                ((Number) r.get(0)).longValue() == 1L,
                ((Number) r.get(1)).longValue(),
                ((Number) r.get(2)).longValue());
    }
}
