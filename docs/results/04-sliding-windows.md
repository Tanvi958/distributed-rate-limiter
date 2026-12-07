# 04 – Sliding Window Log and Sliding Window Counter

Measured on Redis 7.4.11 (Docker `redis:7`).

## Burst test (50 simultaneous requests, limit 5 per 60 s)

| Algorithm | Run 1 (200 / 429) | Run 2 (200 / 429) | Run 3 (200 / 429) | Expected allowed |
|---|---|---|---|---|
| Sliding window log | 5 / 45 | 5 / 45 | 5 / 45 | 5 |
| Sliding window counter | 5 / 45 | 5 / 45 | 5 / 45 | 5 |

## Redis state after 5 requests

| Algorithm | What Redis stores | MEMORY USAGE |
|---|---|---:|
| Sliding window log | sorted set with 5 entries (unique id + millisecond timestamp) | 312 bytes |
| Sliding window counter | one counter key with value 5 | 64 bytes |

Earlier measurement on Redis 5.0.14 (before switching to the Docker Redis 7): 304 bytes for the log, 60 bytes for the counter.

## How they differ

- **Log:** stores a timestamp for every accepted request in the window. Exact. Memory grows with the limit.
- **Counter:** stores two integers per client (current and previous window). Approximate, because it assumes the previous window's requests were evenly spread across it.

## Why the Lua script matters here too

Both algorithms read state, decide, and write. Without a script, concurrent requests would interleave exactly as in the naive test. In the log, the cleanup, count, and insert must be one atomic step.

## Next

At a limit of 5 the memory gap is small. The benchmark phase measures it at a limit of 1000, where the log can hold up to 1000 entries per client while the counter stays tiny.