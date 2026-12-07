package com.ratelimiter_service.ratelimiter_service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Component
@Profile("benchmark")
public class BenchmarkRunner implements CommandLineRunner {

    private static final int CLIENTS = 100;
    private static final int LIMIT = 500;
    private static final long WINDOW_MS = 600_000L;
    private static final String PREFIX = "bench-mem-";

    @FunctionalInterface
    private interface Call {
        boolean allowed(String clientId);
    }

    private record Algo(String name, String keyPattern, Call call) {
    }

    private final TokenBucketLimiter bucket;
    private final SlidingWindowLogLimiter log;
    private final SlidingWindowCounterLimiter counter;
    private final StringRedisTemplate redis;
    private final ApplicationContext context;

    private final DefaultRedisScript<Long> memoryScript = new DefaultRedisScript<>(
            "return redis.call('MEMORY','USAGE',KEYS[1])", Long.class);

    public BenchmarkRunner(TokenBucketLimiter bucket,
            SlidingWindowLogLimiter log,
            SlidingWindowCounterLimiter counter,
            StringRedisTemplate redis,
            ApplicationContext context) {
        this.bucket = bucket;
        this.log = log;
        this.counter = counter;
        this.redis = redis;
        this.context = context;
    }

    @Override
    public void run(String... args) {
        boolean failed = false;
        try {
            memoryExperiment();
        } catch (Exception e) {
            e.printStackTrace();
            failed = true;
        }
        int code = failed ? 1 : 0;
        System.exit(SpringApplication.exit(context, () -> code));
    }

    private void memoryExperiment() {
        System.out.println("=== MEMORY BENCHMARK ===");
        System.out.println("clients=" + CLIENTS + ", requests per client=" + LIMIT + ", limit=" + LIMIT);

        List<Algo> algos = List.of(
                new Algo("token bucket", "bucket:" + PREFIX + "*",
                        id -> bucket.isAllowed(id, LIMIT, LIMIT / 600.0)),
                new Algo("sliding window log", "swlog:" + PREFIX + "*",
                        id -> log.isAllowed(id, LIMIT, WINDOW_MS)),
                new Algo("sliding window counter", "swc:" + PREFIX + "*",
                        id -> counter.isAllowed(id, LIMIT, WINDOW_MS)));

        List<String> rows = new ArrayList<>();
        for (Algo a : algos) {
            deleteKeys(a.keyPattern());
            long allowed = 0;
            for (int c = 0; c < CLIENTS; c++) {
                String id = PREFIX + c;
                for (int i = 0; i < LIMIT; i++) {
                    if (a.call().allowed(id)) {
                        allowed++;
                    }
                }
                if ((c + 1) % 25 == 0) {
                    System.out.println("  progress: " + a.name() + " " + (c + 1) + "/" + CLIENTS);
                }
            }
            Set<String> keys = keysOf(a.keyPattern());
            long total = 0;
            for (String k : keys) {
                total += memoryUsage(k);
            }
            rows.add(String.format("| %s | %d / %d | %d | %d |",
                    a.name(), allowed, (long) CLIENTS * LIMIT, keys.size(), total / CLIENTS));
            deleteKeys(a.keyPattern());
        }

        System.out.println();
        System.out.println("| Algorithm | Allowed / sent | Keys | Avg bytes per client |");
        System.out.println("|---|---:|---:|---:|");
        rows.forEach(System.out::println);
        System.out.println("=== DONE ===");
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

    private long memoryUsage(String key) {
        Long result = redis.execute(memoryScript, List.of(key));
        return result == null ? 0L : result;
    }
}