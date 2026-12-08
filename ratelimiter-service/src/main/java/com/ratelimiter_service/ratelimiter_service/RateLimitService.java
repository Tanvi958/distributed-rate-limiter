package com.ratelimiter_service.ratelimiter_service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);

    private static final Set<String> ALGORITHMS = Set.of(
            "fixed-window", "token-bucket", "sliding-window-log", "sliding-window-counter");

    private final TenantProperties tenants;
    private final RateLimitEngine engine;

    public RateLimitService(TenantProperties tenants, RateLimitEngine engine) {
        this.tenants = tenants;
        this.engine = engine;
    }

    @PostConstruct
    void validate() {
        tenants.getTenants().forEach((name, t) -> {
            if (!ALGORITHMS.contains(t.getAlgorithm())) {
                throw new IllegalStateException(
                        "Tenant '" + name + "' has unknown algorithm '" + t.getAlgorithm() + "'");
            }
            if (t.getLimit() <= 0 || t.getWindowSeconds() <= 0) {
                throw new IllegalStateException(
                        "Tenant '" + name + "' needs a positive limit and window-seconds");
            }
        });
    }

    public Optional<CheckResult> check(String tenantId, String key) {
        TenantProperties.Tenant t = tenants.getTenants().get(tenantId);
        if (t == null) {
            return Optional.empty();
        }

        String clientId = tenantId + ":" + key;
        long windowMs = t.getWindowSeconds() * 1000L;
        try {
            LimitDecision d = switch (t.getAlgorithm()) {
                case "fixed-window" -> engine.fixedWindow(clientId, t.getLimit(), windowMs);
                case "token-bucket" -> engine.tokenBucket(clientId, t.getLimit(),
                        (double) t.getLimit() / t.getWindowSeconds());
                case "sliding-window-log" -> engine.slidingLog(clientId, t.getLimit(), windowMs);
                case "sliding-window-counter" -> engine.slidingCounter(clientId, t.getLimit(), windowMs);
                default -> throw new IllegalStateException("Unknown algorithm " + t.getAlgorithm());
            };
            return Optional.of(new CheckResult(
                    d.allowed() ? CheckResult.Outcome.ALLOWED : CheckResult.Outcome.REJECTED,
                    t.getLimit(), t.getAlgorithm(), d.remaining(), d.retryAfterMs()));
        } catch (DataAccessException e) {
            boolean closed = "closed".equalsIgnoreCase(t.getFailureMode());
            log.warn("Rate limiter backend unavailable for tenant '{}' ({}): {}",
                    tenantId, closed ? "failing closed" : "failing open", e.getMessage());
            return Optional.of(new CheckResult(
                    closed ? CheckResult.Outcome.FAIL_CLOSED : CheckResult.Outcome.FAIL_OPEN,
                    t.getLimit(), t.getAlgorithm(), 0, 0));
        }
    }
}
