
# Race Condition Test – Naive Rate Limiter

## Test Setup

- **Concurrent requests:** 50
- **Rate limit:** 5 requests
- **Endpoint:** `/naive/user1`
- **Application URL:** `http://localhost:8081`
- **Redis key:** `naive:user1`
- **Test method:** 50 simultaneous requests using a 50-thread barrier in PowerShell.

## Test Results

| HTTP Status | Number of Requests |
|---|---:|
| 200 OK | 47 |
| 429 Too Many Requests | 3 |

**Final Redis value:** 5

**Expected behavior:** Only 5 requests should have been allowed.

**Actual behavior:** 47 requests were allowed, demonstrating a race condition.

## Why It Broke

The naive rate limiter performs three separate operations: reading the Redis counter, checking the limit, and updating the counter. These operations are not atomic.

When multiple requests arrive simultaneously, several threads can read the same counter value before another thread updates it. As a result, multiple requests pass the limit check, and their increments overwrite each other.

This is why 47 requests were allowed even though the configured limit was only 5.
