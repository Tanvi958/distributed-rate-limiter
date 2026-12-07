# 09 – Benchmark: Latency and Throughput

## Setup

- 16 client threads, 2000 calls per thread per measurement (32,000 calls), 1000 distinct clients
- Limit set to 1,000,000 so every call is allowed (measures the full allow path)
- Warm-up of 200 calls per thread before each measurement
- 3 rounds; the order of the algorithms was **rotated each round** to expose order and drift effects; the median round is reported
- Calls made in-process (no HTTP) through Spring Data Redis, to Redis 7.4.11 in Docker Desktop on Windows, on a laptop running about 30 other containers
- Runner: `LatencyBenchmarkRunner` with the `latency` Spring profile

## Throughput per round (ops/s)

| Algorithm | Round 1 | Round 2 | Round 3 |
|---|---:|---:|---:|
| Naive (GET + SET, not atomic) | 4440 | 2272 | 3594 |
| Fixed window (Lua) | 3652 | 1863 | 3133 |
| Token bucket (Lua) | 2568 | 1649 | 2369 |
| Sliding window log (Lua) | 2260 | 1496 | 2639 |
| Sliding window counter (Lua) | 2119 | 1593 | 2519 |

## Median round

| Algorithm | Throughput (ops/s) | p50 (ms) | p95 (ms) | p99 (ms) |
|---|---:|---:|---:|---:|
| Naive (GET + SET, not atomic) | 3594 | 3.93 | 7.48 | 9.22 |
| Fixed window (Lua) | 3133 | 4.65 | 9.09 | 12.91 |
| Token bucket (Lua) | 2369 | 5.52 | 16.23 | 22.55 |
| Sliding window log (Lua) | 2260 | 5.93 | 16.46 | 20.71 |
| Sliding window counter (Lua) | 2119 | 5.61 | 18.74 | 22.54 |

## What the results support

- **Naive is fastest and fixed window is second in every round**, including a round where the naive limiter ran last. The ordering is real.
- **Token bucket, sliding window log, and sliding window counter cannot be told apart.** Their order changed between rounds, and the gaps between them (about 2,100 to 2,400 ops/s) are smaller than the round-to-round variation.
- **The cost of atomicity** is about 13% lower throughput for the fixed window and roughly one third lower for the other three, compared with the naive limiter, by median. The naive limiter is faster only because it is wrong: it allowed 47 of 50 requests with a limit of 5 (see `01-race-condition.md`).
- **Memory and accuracy differ far more than speed does** (see `07-benchmark-memory.md` and `08-benchmark-accuracy.md`), so speed should not decide between the three slow ones.

## Why the first single pass was misleading

A first run measured each algorithm once, in a fixed order, and throughput fell in exactly that order (4674, 3540, 2848, 2290, 1822), with a p99 of 53 ms for the sliding window log. Rotating the order showed the sliding window counter beating the token bucket in round 3 and the log's p99 dropping to about 21 ms in the median round, so that single pass partly reflected the machine slowing down, not the algorithms.

## Caveats

- Absolute numbers reflect Docker Desktop networking on Windows and a busy laptop. A p50 of 4 to 6 ms is much slower than Redis on a dedicated machine, so these numbers are not the service's capacity.
- Three rounds is a small sample. Treat gaps smaller than the round-to-round variation as noise.
- All calls were allowed. Rejected calls may cost differently.
- The Spring Data Redis client shares one connection across threads, which limits throughput.