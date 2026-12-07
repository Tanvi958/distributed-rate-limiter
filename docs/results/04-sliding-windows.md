# 04 – Sliding Window Log and Sliding Window Counter

## Burst test (50 simultaneous requests, limit 5 per 60 s)

| Algorithm | Run 1 | Run 2 | Run 3 | Expected |
|---|---|---|---|---|
| Sliding window log | 5 / 45 | 5 / 45 | 5 / 45 | 5 allowed |
| Sliding window counter | 5 / 45 | 5 / 45 | 5 / 45 | 5 allowed |

(each cell is 200 count / 429 count)

## Redis state after 5 requests

- Sliding window log: 5 entries in a sorted set (`swlog:user2`), `MEMORY USAGE = 304` bytes
- Sliding window counter: single counter value `5` (`swc:user2:29943738`), `MEMORY USAGE = 60` bytes

## How they differ

- **Log:** stores a timestamp per accepted request. Exact. Memory grows with the limit.
- **Counter:** stores two integers per client. Approximate, because it assumes the previous window's requests were evenly spread.

## Why the Lua script matters here too

Both algorithms read state, decide, and write. Without a script, concurrent requests would interleave exactly as in the naive test. In the log, the cleanup, count, and insert must be one atomic step.
