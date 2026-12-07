package com.ratelimiter_service.ratelimiter_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SkewDemoController {

    private final TokenBucketLimiter limiter;

    public SkewDemoController(TokenBucketLimiter limiter) {
        this.limiter = limiter;
    }

    @GetMapping("/skew/token-bucket/{clientId}")
    public ResponseEntity<String> skew(@PathVariable String clientId,
            @RequestParam(defaultValue = "0") long skewMs) {
        boolean allowed = limiter.isAllowedAt(clientId, 5, 1.0, System.currentTimeMillis() + skewMs);
        return respond(allowed);
    }

    @GetMapping("/redis-time/token-bucket/{clientId}")
    public ResponseEntity<String> redisTime(@PathVariable String clientId,
            @RequestParam(defaultValue = "0") long skewMs) {
        // skewMs is accepted only so the same test can be used; Redis time ignores it.
        boolean allowed = limiter.isAllowedRedisClock(clientId, 5, 1.0);
        return respond(allowed);
    }

    private ResponseEntity<String> respond(boolean allowed) {
        return allowed
                ? ResponseEntity.ok("allowed")
                : ResponseEntity.status(429).body("rate limited");
    }
}