package com.ratelimiter_service.ratelimiter_service;

public record CheckResult(Outcome outcome, int limit, String algorithm, long remaining, long retryAfterMs) {

    public enum Outcome { ALLOWED, REJECTED, FAIL_OPEN, FAIL_CLOSED }
}
