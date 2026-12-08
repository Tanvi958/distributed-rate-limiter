package io.github.tanvi958.ratelimiter;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
public class RateLimitAspect {

    private final RateLimitClient client;

    public RateLimitAspect(RateLimitClient client) {
        this.client = client;
    }

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        String key = resolveKey(rateLimit);
        RateLimitClient.Result result = client.check(rateLimit.tenant(), key);
        if (!result.allowed()) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded for tenant " + rateLimit.tenant(),
                    result.degraded() ? 503 : 429,
                    result.retryAfterSeconds());
        }
        return joinPoint.proceed();
    }

    private String resolveKey(RateLimit rateLimit) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return "anonymous";
        }
        HttpServletRequest request = attributes.getRequest();
        if (!rateLimit.keyHeader().isEmpty()) {
            String value = request.getHeader(rateLimit.keyHeader());
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return request.getRemoteAddr();
    }
}
