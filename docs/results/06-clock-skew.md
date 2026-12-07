# 06 – Clock Skew

## The problem

The token bucket, sliding window log, and sliding window counter take `now` from the application server's clock. With several app servers, those clocks differ. Redis stores timestamps written by all of them, so a server whose clock is behind can move the stored timestamp backwards.

## Test (simulated skew)

An endpoint accepts `skewMs`, which shifts the time the server reports. Bucket: capacity 5, refill 1 token per second.

1. Server A (correct clock) sends 6 requests to drain the bucket.
2. Server B (clock 10 s behind) sends 1 request.
3. Server A sends 5 more requests.

| Step | Clock from the app server (bug) | Clock from Redis TIME (fix) |
|---|---|---|
| A drains the bucket (6 requests) | 200 200 200 200 200 429 | 200 200 200 200 200 429 |
| B, 10 s behind (1 request) | 429 | 429 |
| A again (5 requests) | 429 429 429 429 429 |

## Why the bug happens

Server B's request is rejected, but the script still writes `ts` with B's time, which is 10 seconds in the past. Server A's next request sees a 10 second gap since `ts`, refills the bucket to full, and lets 5 requests through even though the true refill since the drain was a fraction of a second.

## The fix

`token_bucket_redis_time.lua` reads the time with `redis.call('TIME')` inside the script. Every request from every app server is measured against the same single clock, so skew between app servers has no effect.

## Trade-offs and caveats

- Redis becomes the single source of time. That is the right choice here, because Redis is already the single source of state.
- `TIME` inside a script that then writes requires Redis 5 or later. This project runs Redis 7.4.11.
- If Redis fails over to a replica whose clock differs from the old primary, stored timestamps can look like they jump. The `math.max(0, ...)` clamp protects against the clock going backwards but cannot detect a forward jump.
- Fixed window needs no change: its expiry is handled by Redis TTLs, which already use Redis's clock.
- Sliding window log and counter still take time from the app server in the current code and would need the same change (`TIME` inside the script) before being used with multiple servers.