package com.ratelimiter_service.ratelimiter_service;

public record LimitDecision(boolean allowed, long remaining, long retryAfterMs) {}
