# 05 – Failure Modes: Redis Down

## Configuration

- `ratelimiter.failure-mode=open|closed`
- Redis command timeout 200 ms, connect timeout 200 ms
- Endpoint under test: `/safe/token-bucket/user1`
- Redis 7.4.11 in Docker, stopped with `docker stop` and restarted with `docker start`

## Observed behavior

| Situation | HTTP status | X-RateLimit-Degraded header | Response time |
|---|---|---|---|
| Redis healthy | 200 | none | not measured |
| Redis stopped, fail-open | 200 | fail-open | 260 ms |
| Redis stopped, fail-closed | 503 | fail-closed | 570 ms |
| Redis restarted (no app restart) | 200 | none | not measured |

The application reconnected to Redis on its own after `docker start`.

## Trade-off

| | Fail-open | Fail-closed |
|---|---|---|
| Users during outage | Keep working | Blocked with 503 |
| Protection during outage | None | Full |
| Risk | Abuse or overload while the limiter is blind | Self-inflicted outage |
| Good fit | Public read APIs, cheap endpoints | Login, SMS or email sending, payments |

## Choosing for a login endpoint

Fail-closed. The limiter exists to stop password-guessing, so letting every request through when Redis is down removes the protection exactly when an attacker could benefit. The cost is that logins fail during the outage, which is why the response is a clear 503 and not a misleading 429.

## Why timeouts matter

Without a short timeout the Redis client waits up to 60 seconds for a hung Redis, so one slow dependency can stall every request thread. A limiter must fail fast. Both modes answered in well under a second here.

## Why 503 and not 429

429 means the client sent too many requests. In fail-closed mode the fault is on our side, so 503 tells clients and monitoring the truth and lets clients retry sensibly.

## Operational notes

- Each degraded decision logs a WARN so a silent fail-open is noticed.
- The response carries an `X-RateLimit-Degraded` header so clients and dashboards can see the limiter was degraded.
- The catch covers all Redis data-access errors, so a bug in a Lua script would also trigger the fallback. The WARN log is what exposes it.