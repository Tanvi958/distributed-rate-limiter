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

    public DemoController(NaiveRateLimiter naiveLimiter,
                          LuaFixedWindowLimiter luaLimiter,
                          TokenBucketLimiter tokenBucketLimiter) {
        this.naiveLimiter = naiveLimiter;
        this.luaLimiter = luaLimiter;
        this.tokenBucketLimiter = tokenBucketLimiter;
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

    private ResponseEntity<String> respond(boolean allowed) {
        return allowed
                ? ResponseEntity.ok("allowed")
                : ResponseEntity.status(429).body("rate limited");
    }
}
