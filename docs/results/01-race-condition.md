# 01 – Race Condition in the Naive Rate Limiter

## Test setup

- **Concurrent requests:** 50, released at the same moment (50-thread barrier in PowerShell)
- **Rate limit:** 5 requests
- **Endpoint:** `/naive/user1` and `/naive/user2`
- **Application URL:** `http://localhost:8081`
- **Redis keys:** `naive:user1`, `naive:user2` (deleted before each run)
- **Scripts:** `scripts/concurrency-test.ps1`, `scripts/run-test.ps1`

## Results

| Run | Endpoint | 200 OK (allowed) | 429 (rejected) | Expected allowed |
|---|---|---:|---:|---:|
| 1 | /naive/user1 | 47 | 3 | 5 |
| 2 | /naive/user1 | 20 | 30 | 5 |
| 3 | /naive/user2 | 38 | 12 | 5 |
| 4 | /naive/user1 | 31 | 19 | 5 |
| 5 | /naive/user1 | 46 | 4 | 5 |
| 6 | /naive/user1 | 15 | 35 | 5 |

Final Redis value after run 1: `5`, even though 47 requests were allowed.

## Why it broke

The naive limiter does three separate Redis operations: READ the counter, CHECK it against the limit, WRITE count + 1. Other requests can run between those steps.

Many threads read the same old count (for example 0, 1, 2) before any of them wrote back. Each then wrote its own `count + 1`, overwriting the others (a lost update). That is why the counter ended at 5 while 47 requests got through.

## Key observations

- Across six runs the number of allowed requests ranged from 15 to 47 (limit was 5). It is never 5 and changes every run.
- The bug depends on timing, so it is non-deterministic. That makes race conditions hard to reproduce and dangerous in production.
- Redis executes each command correctly. The problem is that our logic spans several commands.
- A Java `synchronized` lock would not fix this across multiple servers, because the lock lives in one JVM's memory.

## Fix

Make read-check-write one atomic operation using a Redis Lua script. ../implementations/lua-fix-race.md`.


## Re-run on Redis 7.4.11 (Docker)

| Run | Endpoint | 200 OK (allowed) | 429 (rejected) | Expected allowed |
|---|---|---:|---:|---:|
| 7 | /naive/user1 | 50 | 0 | 5 |
| 8 | /naive/user1 | 50 | 0 | 5 |
| 9 | /naive/user1 | 50 | 0 | 5 |

Runs 1 to 6 were made against a local Windows Redis 5.0.14; runs 7 to 9 against Docker `redis:7` (7.4.11). With the slower round trip to the Docker container, all 50 requests passed the check in every run.

**Insight:** the race window is roughly one round trip between the read and the write. The higher the latency to Redis, the more requests slip through. In production, where Redis is on another machine, the naive approach is even worse.