# 10 – Two Application Instances Share One Limit

## Setup

- Rate limiter service on port 8081 (tenant `free`: 10 requests per 60 s, sliding window counter), one Redis
- Two instances of `sample-app` on ports 9001 and 9002, each using `@RateLimit(tenant = "free", keyHeader = "X-API-Key")`
- 12 requests with the same API key, alternating between the two instances

## Result

Requests 1 to 10 returned 200 (5 from each instance). Requests 11 and 12 returned 429, one from each instance.

```text
9001:200 9002:200 9001:200 9002:200 9001:200 9002:200 9001:200 9002:200 9001:200 9002:200 9001:429 9002:429
```

## Why

Both instances ask the same central service, and the service keeps the count in Redis. Counting inside each application would have allowed 10 requests per instance, 20 in total.

## Note

Fail behavior: if the service is unreachable the starter fails open or closed according to `ratelimiter.client.fail-mode`, with 300 ms connect and 500 ms read timeouts.
