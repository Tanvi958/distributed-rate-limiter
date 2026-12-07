package com.ratelimiter_service.ratelimiter_service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Component
@Profile("accuracy")
public class AccuracyBenchmarkRunner implements CommandLineRunner {

    private static final int LIMIT = 100;
    private static final long WINDOW_MS = 2000L;
    private static final int RUNS = 3;
    private static final int THREADS = 16;
    private static final String PREFIX = "bench-acc-";

    @FunctionalInterface
    private interface Call {
        boolean allowed(String clientId);
    }

    private record Algo(String name, String keyPattern, Call call) {
    }

    private final LuaFixedWindowLimiter fixed;
    private final TokenBucketLimiter bucket;
    private final SlidingWindowLogLimiter log;
    private final SlidingWindowCounterLimiter counter;
    private final StringRedisTemplate redis;
    private final ApplicationContext context;

    public AccuracyBenchmarkRunner(LuaFixedWindowLimiter fixed,
            TokenBucketLimiter bucket,
            SlidingWindowLogLimiter log,
            SlidingWindowCounterLimiter counter,
            StringRedisTemplate redis,
            ApplicationContext context) {
        this.fixed = fixed;
        this.bucket = bucket;
        this.log = log;
        this.counter = counter;
        this.redis = redis;
        this.context = context;
    }

    @Override
    public void run(String... args) {
        boolean failed = false;
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            accuracyExperiment(pool);
        } catch (Exception e) {
            e.printStackTrace();
            failed = true;
        } finally {
            pool.shutdownNow();
        }
        int code = failed ? 1 : 0;
        System.exit(SpringApplication.exit(context, () -> code));
    }

    private void accuracyExperiment(ExecutorService pool) throws Exception {
        System.out.println("=== ACCURACY BENCHMARK ===");
        System.out.println("limit=" + LIMIT + " per " + WINDOW_MS + " ms, runs=" + RUNS);

        List<Algo> algos = List.of(
                new Algo("fixed window", "fixed:" + PREFIX + "*",
                        id -> fixed.isAllowed(id, LIMIT, (int) (WINDOW_MS / 1000))),
                new Algo("token bucket", "bucket:" + PREFIX + "*",
                        id -> bucket.isAllowed(id, LIMIT, LIMIT * 1000.0 / WINDOW_MS)),
                new Algo("sliding window log", "swlog:" + PREFIX + "*",
                        id -> log.isAllowed(id, LIMIT, WINDOW_MS)),
                new Algo("sliding window counter", "swc:" + PREFIX + "*",
                        id -> counter.isAllowed(id, LIMIT, WINDOW_MS)));

        List<String> rows = new ArrayList<>();
        for (Algo a : algos) {
            deleteKeys(a.keyPattern());
            List<Integer> totals = new ArrayList<>();
            for (int r = 1; r <= RUNS; r++) {
                int total = boundaryBurst(pool, a.call(), PREFIX + r);
                totals.add(total);
                System.out.println("  " + a.name() + " run " + r + ": allowed " + total);
            }
            deleteKeys(a.keyPattern());
            rows.add(String.format("| %s | %d | %d | %d |",
                    a.name(), totals.get(0), totals.get(1), totals.get(2)));
        }

        System.out.println();
        System.out.println("Allowed in the two bursts (99 before + 100 after the boundary); limit = " + LIMIT);
        System.out.println("| Algorithm | Run 1 | Run 2 | Run 3 |");
        System.out.println("|---|---:|---:|---:|");
        rows.forEach(System.out::println);
        System.out.println("=== DONE ===");
    }

    private int boundaryBurst(ExecutorService pool, Call call, String id) throws Exception {
        long now = System.currentTimeMillis();
        long boundary = ((now / WINDOW_MS) + 2) * WINDOW_MS;

        sleepUntil(boundary - WINDOW_MS);
        call.allowed(id);

        sleepUntil(boundary - 300);
        int before = burst(pool, call, id, LIMIT - 1);

        sleepUntil(boundary + 300);
        int after = burst(pool, call, id, LIMIT);

        return before + after;
    }

    private int burst(ExecutorService pool, Call call, String id, int count) throws Exception {
        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            futures.add(pool.submit(() -> call.allowed(id)));
        }
        int allowed = 0;
        for (Future<Boolean> f : futures) {
            if (f.get()) {
                allowed++;
            }
        }
        return allowed;
    }

    private void sleepUntil(long epochMillis) throws InterruptedException {
        long wait = epochMillis - System.currentTimeMillis();
        if (wait > 0) {
            Thread.sleep(wait);
        }
    }

    private Set<String> keysOf(String pattern) {
        Set<String> keys = redis.keys(pattern);
        return keys == null ? Collections.emptySet() : keys;
    }

    private void deleteKeys(String pattern) {
        Set<String> keys = keysOf(pattern);
        if (!keys.isEmpty()) {
            redis.delete(keys);
        }
    }
}
