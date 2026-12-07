# 03 – Token Bucket (Atomic, Lua)

## Configuration

Capacity 5 tokens, refill 1 token per second. State per client: `tokens` and `ts` in a Redis hash.

## Test A: burst of 50 simultaneous requests

| Run | 200 OK | 429 | Expected |
|---|---:|---:|---|
| 1 | 5 | 45 | 5 or 6 |
| 2 | 5 | 45 | 5 or 6 |
| 3 | 5 | 45 | 5 or 6 |

## Test B: refill behavior

- 6 quick requests: `200 200 200 200 200 429`
- After waiting 3 seconds, 5 more requests: `200 200 200 429 429`
- Redis state afterwards: `tokens = 0.30099999999999988`, `ts = 1796584382619`

## How it works

Tokens are not added by a background job. On each request the script computes elapsed time times the refill rate, adds that many tokens up to the capacity, then takes one token if at least one is available. Reading the state, computing the refill, and writing it back all happen inside one Lua script, so concurrent requests cannot interleave.

## Trade-offs

- Allows bursts up to the capacity while enforcing the average refill rate.
- Cheap in memory: two fields per client regardless of traffic.
- Depends on the clock that supplies `now` (to be examined in the clock-skew phase).


## Re-verified on Redis 7.4.11 (Docker)

Burst test, three runs of 50 simultaneous requests: 5 allowed, 45 rejected in every run.
