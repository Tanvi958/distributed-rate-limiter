package com.ratelimiter_service.ratelimiter_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class DemoController {

    private final NaiveRateLimiter naiveLimiter;

    public DemoController(NaiveRateLimiter naiveLimiter) {
        this.naiveLimiter = naiveLimiter;
    }

    @GetMapping("/naive/{clientId}")
    public ResponseEntity<String> naive(@PathVariable String clientId) {
        boolean allowed = naiveLimiter.isAllowed(clientId, 5, 60);
        return allowed
                ? ResponseEntity.ok("allowed")
                : ResponseEntity.status(429).body("rate limited");
    }
}
