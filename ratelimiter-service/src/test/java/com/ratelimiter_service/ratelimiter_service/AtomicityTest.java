package com.ratelimiter_service.ratelimiter_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Testcontainers
class AtomicityTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7").withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    LuaFixedWindowLimiter fixed;
    @Autowired
    TokenBucketLimiter bucket;
    @Autowired
    SlidingWindowLogLimiter slidingLog;
    @Autowired
    SlidingWindowCounterLimiter slidingCounter;
    @Autowired
    RateLimitService service;

    private int hammer(Predicate<String> call) throws Exception {
        int threads = 50;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        String id = "t-" + UUID.randomUUID();
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                return call.test(id);
            }));
        }
        start.countDown();
        int allowed = 0;
        for (Future<Boolean> f : futures) {
            if (f.get()) {
                allowed++;
            }
        }
        pool.shutdownNow();
        return allowed;
    }

    @Test
    void fixedWindowAllowsExactlyTheLimit() throws Exception {
        assertEquals(5, hammer(id -> fixed.isAllowed(id, 5, 60)));
    }

    @Test
    void tokenBucketDoesNotExceedCapacityByMoreThanOneRefill() throws Exception {
        int allowed = hammer(id -> bucket.isAllowedRedisClock(id, 5, 1.0));
        assertTrue(allowed >= 5 && allowed <= 6, "allowed=" + allowed);
    }

    @Test
    void slidingLogAllowsExactlyTheLimit() throws Exception {
        assertEquals(5, hammer(id -> slidingLog.isAllowed(id, 5, 60_000L)));
    }

    @Test
    void slidingCounterAllowsExactlyTheLimit() throws Exception {
        assertEquals(5, hammer(id -> slidingCounter.isAllowed(id, 5, 3_600_000L)));
    }

    @Test
    void loginTenantAllowsExactlyFiveConcurrently() throws Exception {
        int allowed = hammer(id ->
                service.check("login", id).orElseThrow().outcome() == CheckResult.Outcome.ALLOWED);
        assertEquals(5, allowed);
    }

    @Test
    void tenantsDoNotShareCounters() {
        String key = "iso-" + UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            assertEquals(CheckResult.Outcome.ALLOWED, service.check("login", key).orElseThrow().outcome());
        }
        assertEquals(CheckResult.Outcome.REJECTED, service.check("login", key).orElseThrow().outcome());
        assertEquals(CheckResult.Outcome.ALLOWED, service.check("free", key).orElseThrow().outcome());
    }
}
