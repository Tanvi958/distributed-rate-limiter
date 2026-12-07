package com.ratelimiter_service.ratelimiter_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Service
public class ResilientTokenBucket {

    public enum Decision { ALLOWED, REJECTED, FAIL_OPEN_ALLOWED, FAIL_CLOSED_BLOCKED }

    private static final Logger log = LoggerFactory.getLogger(ResilientTokenBucket.class);

    private final TokenBucketLimiter limiter;
    private final boolean failClosed;

    public ResilientTokenBucket(TokenBucketLimiter limiter,
                                @Value("${ratelimiter.failure-mode:open}") String failureMode) {
        this.limiter = limiter;
        this.failClosed = "closed".equalsIgnoreCase(failureMode);
    }

    public Decision check(String clientId, int capacity, double refillPerSecond) {
        try {
            boolean allowed = limiter.isAllowed(clientId, capacity, refillPerSecond);
            return allowed ? Decision.ALLOWED : Decision.REJECTED;
        } catch (DataAccessException e) {
            log.warn("Rate limiter backend unavailable ({}): {}",
                    failClosed ? "failing closed" : "failing open", e.getMessage());
            return failClosed ? Decision.FAIL_CLOSED_BLOCKED : Decision.FAIL_OPEN_ALLOWED;
        }
    }
}
