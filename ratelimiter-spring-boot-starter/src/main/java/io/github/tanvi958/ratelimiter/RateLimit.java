package io.github.tanvi958.ratelimiter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** Tenant name configured in the rate limiter service. */
    String tenant();

    /** Request header that identifies the caller. Empty means use the remote address. */
    String keyHeader() default "";
}
