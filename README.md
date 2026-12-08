# Distributed Rate Limiter as a Service

![CI](https://github.com/Tanvi958/distributed-rate-limiter/actions/workflows/ci.yml/badge.svg)

A rate limiter that many applications share. It runs four algorithms as atomic Redis Lua scripts, serves per-tenant limits over a small HTTP API, and ships a Spring Boot starter so any app can protect an endpoint with one annotation.

**Live demo:** <https://distributed-rate-limiter-9ia9.onrender.com/v1/check/free/try-me> (free hosting: the first request after idle can take about a minute)

## Architecture

```mermaid
flowchart LR
    A1[App instance 1<br/>@RateLimit] -->|GET /v1/check/tenant/key| S[Rate limiter service<br/>Spring Boot]
    A2[App instance 2<br/>@RateLimit] -->|GET /v1/check/tenant/key| S
    S -->|EVALSHA Lua| R[(Redis)]
```

## Use it in your app

```java
@RateLimit(tenant = "free", keyHeader = "X-API-Key")
@GetMapping("/hello")
public String hello() { ... }
```

```
ratelimiter.client.base-url=https://your-name.onrender.com
ratelimiter.client.fail-mode=open
```

## API

`GET /v1/check/{tenant}/{key}` returns `200` (allowed), `429` (rejected), or `503` (limiter unavailable and the tenant fails closed). Headers: `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After`, `X-RateLimit-Degraded`.

Tenants are configured in `application.properties`:

```
ratelimiter.tenants.login.algorithm=sliding-window-log
ratelimiter.tenants.login.limit=5
ratelimiter.tenants.login.window-seconds=60
ratelimiter.tenants.login.failure-mode=closed
```

Algorithms: `fixed-window`, `token-bucket`, `sliding-window-log`, `sliding-window-counter`.

## What I measured

Full write-ups are in [`docs/results`](docs/results).

| Question | Result |
|---|---|
| What happens without Lua? | 50 simultaneous requests against a limit of 5: **15 to 50 were allowed**, different every run (`01`) |
| Does the Lua script fix it? | Exactly 5 allowed on every run, for all four algorithms (`02` to `04`) |
| Memory per client (limit 500) | Counter 72 B, token bucket 118 B, **sliding window log 59,792 B (about 830x)** (`07`) |
| Accuracy across a window boundary (limit 100) | Fixed window **199**, token bucket 131 to 132, counter 116, log **exactly 100** (`08`) |
| Speed | The three slower algorithms cannot be told apart; atomicity costs roughly 13% to 35% of throughput (`09`) |
| Two app instances | Share one limit: exactly 10 of 12 allowed (`10`) |

## Design decisions

- **Atomicity:** every algorithm is a single Lua script, so read, decide, and write cannot interleave.
- **Clock skew:** time comes from Redis `TIME` inside the scripts, so app servers with different clocks cannot corrupt state (`06`).
- **Redis down:** each tenant chooses fail-open or fail-closed; Redis timeouts are short so the limiter fails fast (`05`).
- **Choosing an algorithm:** log for small exact limits such as logins; counter for large scale; token bucket when bursts are fine; fixed window only when a 2x burst at boundaries is acceptable (`08`).

## Known limits

- The sliding window counter builds key names inside its script, so a Redis Cluster would need hash tags.
- Free hosting spins down when idle and its Redis loses data on restart (counters are short-lived, so this is harmless).

## Run locally

```
docker compose up -d --build
curl -i http://localhost:8081/v1/check/free/user-1
```

Tests (need Docker): `cd ratelimiter-service && ./mvnw test`
