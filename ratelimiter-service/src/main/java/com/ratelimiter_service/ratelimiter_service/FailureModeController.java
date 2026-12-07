package com.ratelimiter_service.ratelimiter_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FailureModeController {

    private final ResilientTokenBucket resilient;

    public FailureModeController(ResilientTokenBucket resilient) {
        this.resilient = resilient;
    }

    @GetMapping("/safe/token-bucket/{clientId}")
    public ResponseEntity<String> safeTokenBucket(@PathVariable String clientId) {
        ResilientTokenBucket.Decision decision = resilient.check(clientId, 5, 1.0);
        return switch (decision) {
            case ALLOWED -> ResponseEntity.ok("allowed");
            case REJECTED -> ResponseEntity.status(429).body("rate limited");
            case FAIL_OPEN_ALLOWED -> ResponseEntity.ok()
                    .header("X-RateLimit-Degraded", "fail-open")
                    .body("allowed (limiter degraded)");
            case FAIL_CLOSED_BLOCKED -> ResponseEntity.status(503)
                    .header("X-RateLimit-Degraded", "fail-closed")
                    .body("limiter unavailable");
        };
    }
}
