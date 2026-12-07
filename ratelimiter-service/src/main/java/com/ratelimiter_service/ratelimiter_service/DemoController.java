package com.ratelimiter_service.ratelimiter_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {

    private final NaiveRateLimiter naiveLimiter;
    private final LuaFixedWindowLimiter luaLimiter;
    private final TokenBucketLimiter tokenBucketLimiter;
    private final SlidingWindowLogLimiter logLimiter;
    private final SlidingWindowCounterLimiter counterLimiter;

    public DemoController(NaiveRateLimiter naiveLimiter,
                          LuaFixedWindowLimiter luaLimiter,
                          TokenBucketLimiter tokenBucketLimiter,
                          SlidingWindowLogLimiter logLimiter,
                          SlidingWindowCounterLimiter counterLimiter) {
        this.naiveLimiter = naiveLimiter;
        this.luaLimiter = luaLimiter;
        this.tokenBucketLimiter = tokenBucketLimiter;
        this.logLimiter = logLimiter;
        this.counterLimiter = counterLimiter;
    }

    @GetMapping("/naive/{clientId}")
    public ResponseEntity<String> naive(@PathVariable String clientId) {
        return respond(naiveLimiter.isAllowed(clientId, 5, 60));
    }

    @GetMapping("/fixed-lua/{clientId}")
    public ResponseEntity<String> fixedLua(@PathVariable String clientId) {
        return respond(luaLimiter.isAllowed(clientId, 5, 60));
    }

    @GetMapping("/token-bucket/{clientId}")
    public ResponseEntity<String> tokenBucket(@PathVariable String clientId) {
        return respond(tokenBucketLimiter.isAllowed(clientId, 5, 1.0));
    }

    @GetMapping("/sliding-log/{clientId}")
    public ResponseEntity<String> slidingLog(@PathVariable String clientId) {
        return respond(logLimiter.isAllowed(clientId, 5, 60_000));
    }

    @GetMapping("/sliding-counter/{clientId}")
    public ResponseEntity<String> slidingCounter(@PathVariable String clientId) {
        return respond(counterLimiter.isAllowed(clientId, 5, 60_000));
    }

    private ResponseEntity<String> respond(boolean allowed) {
        return allowed
                ? ResponseEntity.ok("allowed")
                : ResponseEntity.status(429).body("rate limited");
    }
}
