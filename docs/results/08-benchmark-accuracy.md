# 08 – Benchmark: Accuracy at a Window Boundary

## Setup

- Limit 100 requests per 2000 ms window (token bucket: capacity 100, refill 50 tokens per second)
- Per algorithm, per run: 1 request at the start of a window, then 99 requests 300 ms before the next boundary, then 100 requests 300 ms after it
- Each burst is sent from 16 threads. Reported: requests allowed across the two bursts (99 + 100 sent), 3 runs per algorithm
- Redis 7.4.11 (Docker `redis:7`); runner: `AccuracyBenchmarkRunner` with the `accuracy` Spring profile

## Results

| Algorithm | Run 1 | Run 2 | Run 3 | vs limit of 100 |
|---|---:|---:|---:|---|
| Fixed window | 199 | 199 | 199 | about 2x |
| Token bucket | 132 | 132 | 131 | about 1.3x (by design) |
| Sliding window counter | 116 | 116 | 116 | about 1.16x |
| Sliding window log | 100 | 100 | 100 | exact |

## Reading the results

- **Fixed window** forgets everything at the boundary, so a client can use a full window's allowance just before it ends and another full allowance just after it starts. Here that doubled the limit.
- **Sliding window log** keeps the timestamp of every request, so it counts exactly the requests in the last 2 seconds. It allowed 1 request after the boundary, because only 99 earlier requests were still inside the window.
- **Sliding window counter** estimates the sliding count as `previous x weight + current`. The weight is the fraction of the previous window that still overlaps. 300 ms into the new window the previous window weighs about 85%, so about 15 to 17 extra requests were allowed. The overshoot depends on how far into the new window the burst arrives, and it assumes the previous window's traffic was spread evenly.
- **Token bucket** enforces an average rate and permits bursts up to its capacity. The 99 requests emptied the bucket, then 0.6 s of refill at 50 tokens per second added about 30 more. It measures something different from the others, so the 1.3x is expected, not a violation.

## Which to choose

| Need | Algorithm |
|---|---|
| Exactness with small limits (for example 5 login attempts per minute) | Sliding window log |
| Near-exact limits at very large scale with tiny memory | Sliding window counter |
| Allow short bursts but cap the long-run average rate (typical public APIs) | Token bucket |
| Simplest and cheapest, and a 2x burst at boundaries is acceptable | Fixed window |

See `07-benchmark-memory.md` for the memory cost that goes with each choice: the log costs about 830 times more memory per client than the counter at a limit of 500.

## Caveats

- One adversarial scenario (a burst straddling a boundary), 3 runs each, on a laptop with Docker Desktop.
- The counter's overshoot varies with the timing of the second burst. At 300 ms it is about 16%.
- Sleep timing and thread scheduling add a few milliseconds of jitter, which explains the 1 request difference in the token bucket runs.