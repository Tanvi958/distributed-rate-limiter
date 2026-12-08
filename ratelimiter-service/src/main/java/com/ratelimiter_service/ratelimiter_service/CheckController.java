package com.ratelimiter_service.ratelimiter_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
public class CheckController {

    private final RateLimitService service;

    public CheckController(RateLimitService service) {
        this.service = service;
    }

    @GetMapping("/v1/check/{tenant}/{key}")
    public ResponseEntity<Map<String, Object>> check(@PathVariable String tenant,
                                                     @PathVariable String key) {
        Optional<CheckResult> result = service.check(tenant, key);
        if (result.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("error", "unknown tenant: " + tenant));
        }

        CheckResult r = result.get();
        return switch (r.outcome()) {
            case ALLOWED -> build(200, tenant, key, r, true, null);
            case REJECTED -> build(429, tenant, key, r, false, null);
            case FAIL_OPEN -> build(200, tenant, key, r, true, "fail-open");
            case FAIL_CLOSED -> build(503, tenant, key, r, false, "fail-closed");
        };
    }

    private ResponseEntity<Map<String, Object>> build(int status, String tenant, String key,
                                                      CheckResult r, boolean allowed, String degraded) {
        Map<String, Object> body = Map.of(
                "tenant", tenant,
                "key", key,
                "allowed", allowed,
                "algorithm", r.algorithm(),
                "limit", r.limit(),
                "remaining", r.remaining());

        ResponseEntity.BodyBuilder builder = ResponseEntity.status(status)
                .header("X-RateLimit-Limit", String.valueOf(r.limit()))
                .header("X-RateLimit-Remaining", String.valueOf(r.remaining()));
        if (r.retryAfterMs() > 0) {
            builder.header("Retry-After", String.valueOf(Math.max(1, (r.retryAfterMs() + 999) / 1000)));
        }
        if (degraded != null) {
            builder.header("X-RateLimit-Degraded", degraded);
        }
        return builder.body(body);
    }
}
