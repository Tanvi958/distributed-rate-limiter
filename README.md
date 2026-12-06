# Distributed Rate Limiter as a Service

A Redis-backed rate limiter for Spring Boot. It compares token bucket,
sliding window log, and sliding window counter on the same traffic.

## Status
- [x] Naive limiter and race condition reproduced (up to 47 of 50 requests allowed with limit 5)
- [ ] Atomic Redis Lua limiter
- [ ] Token bucket, sliding window log, sliding window counter
- [ ] Per-tenant config, fail-open/fail-closed, Spring Boot starter
- [ ] Benchmarks and results

## Run locally
docker compose up -d
cd ratelimiter-service
mvn spring-boot:run

## Evidence
See docs/results/.
