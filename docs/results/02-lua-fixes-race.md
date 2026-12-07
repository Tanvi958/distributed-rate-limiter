# 02 – Atomic Lua Script Fixes the Race

## Test setup

- **Concurrent requests:** 50, released at the same moment
- **Rate limit:** 5 requests per 60 seconds
- **Endpoint:** `/fixed-lua/user1`
- **Redis key:** `fixed:user1` (deleted before each run)
- **Script:** `scripts/run-test.ps1`

## Results

| Run | 200 OK (allowed) | 429 (rejected) | Expected allowed |
|---|---:|---:|---:|
| 1 | 5 | 45 | 5 |
| 2 | 5 | 45 | 5 |
| 3 | 5 | 45 | 5 |

## Before vs after

| Implementation | Allowed out of 50 (limit 5) |
|---|---|
| Naive (GET, check, SET) | 15 to 47, different every run |
| Lua script (atomic) | exactly 5, every run |

## Why it works

Redis runs a Lua script as one unit on its single thread. No other command can run in the middle of it. Read, check, and write become one indivisible step, so two requests can no longer both read the same old value.

The script uses `INCR`, which returns the new count in the same step. It sets the expiry only when the count is 1, so the key can never be left without a time-to-live.

## Lesson

Redis being single-threaded makes each command safe. It does not make a sequence of commands safe. Atomicity across several steps needs a script or a transaction.


## Re-verified on Redis 7.4.11 (Docker)

Three runs of 50 simultaneous requests: 5 allowed, 45 rejected in every run.