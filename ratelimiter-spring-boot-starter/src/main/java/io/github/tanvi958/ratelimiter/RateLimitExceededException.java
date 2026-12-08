package io.github.tanvi958.ratelimiter;

public class RateLimitExceededException extends RuntimeException {

    private final int status;
    private final long retryAfterSeconds;

    public RateLimitExceededException(String message, int status, long retryAfterSeconds) {
        super(message);
        this.status = status;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getStatus() {
        return status;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
