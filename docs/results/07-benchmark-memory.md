# 07 – Benchmark: Memory per Client

## Setup

- 100 simulated clients, each sending 500 requests (exactly the limit of 500), so every client ends up with full state
- Limit 500; window 10 minutes for the sliding window algorithms; token bucket capacity 500 refilling 500 per 10 minutes
- Memory measured with `MEMORY USAGE` on every key the algorithm created, divided by 100
- Redis 7.4.11 (Docker `redis:7`); benchmark run in-process (no HTTP), `BenchmarkRunner` with the `benchmark` Spring profile

## Results

| Algorithm | Allowed / sent | Keys | Avg bytes per client | Compared with counter |
|---|---:|---:|---:|---:|
| Token bucket | 50000 / 50000 | 100 | 118 | about 1.6x |
| Sliding window log | 50000 / 50000 | 100 | 59,792 | about 830x |
| Sliding window counter | 50000 / 50000 | 101 | 72 | 1x |

## What it means at scale

Per-client figure multiplied by one million clients, all at their limit:

| Algorithm | Memory for 1,000,000 clients |
|---|---:|
| Sliding window counter | about 72 MB |
| Token bucket | about 118 MB |
| Sliding window log | about 59.8 GB |

## Why

- **Sliding window log:** a sorted set holding one entry (unique id plus timestamp) per accepted request, roughly 120 bytes each. Memory grows with the limit: 500 requests means about 500 entries.
- **Token bucket:** a hash with two fields (`tokens`, `ts`). Fixed size regardless of the limit.
- **Sliding window counter:** one integer per window (two keys at most, current and previous). Fixed size, and the smallest.

## Caveats

- All clients are measured at their full limit, which is the worst case for the log. A client that sent 5 requests costs the log far less.
- The counter shows 101 keys because the 10-minute window boundary passed during the run, so one client's state spread over two keys. This slightly inflates its per-client average (72 instead of about 64 to 65).
- `MEMORY USAGE` includes Redis's per-key overhead, which is part of the real cost.
- Numbers are for Redis 7.4.11. Other versions encode small structures differently.
- Results are from one run on a laptop with Docker Desktop, not a production environment.