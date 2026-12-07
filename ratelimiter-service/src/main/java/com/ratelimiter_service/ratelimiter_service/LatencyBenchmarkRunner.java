package com.ratelimiter_service.ratelimiter_service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Component
@Profile("latency")
public class LatencyBenchmarkRunner implements CommandLineRunner {

    private static final int THREADS = 16;
    private static final int CALLS_PER_THREAD = 2000;
    private static final int WARMUP_PER_THREAD = 200;
    private static final int CLIENTS = 1000;
    private static final int LIMIT = 1_000_000;
    private static final int ROUNDS = 3;
    private static final String PREFIX = "bench-lat-";

    @FunctionalInterface
    private interface Call {
        boolean allowed(String clientId);
    }

    private record Algo(String name, String keyPattern, Call call) {
    }

    private record Row(String name, long calls, double opsPerSec, double p50, double p95, double p99) {
    }

    private final NaiveRateLimiter naive;
    private final LuaFixedWindowLimiter fixed;
    private final TokenBucketLimiter bucket;
    private final SlidingWindowLogLimiter log;
    private final SlidingWindowCounterLimiter counter;
    private final StringRedisTemplate redis;
    private final ApplicationContext context;

    public LatencyBenchmarkRunner(NaiveRateLimiter naive,
            LuaFixedWindowLimiter fixed,
            TokenBucketLimiter bucket,
            SlidingWindowLogLimiter log,
            SlidingWindowCounterLimiter counter,
            StringRedisTemplate redis,
            ApplicationContext context) {
        this.naive = naive;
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
            latencyExperiment(pool);
        } catch (Exception e) {
            e.printStackTrace();
            failed = true;
        } finally {
            pool.shutdownNow();
        }
        int code = failed ? 1 : 0;
        System.exit(SpringApplication.exit(context, () -> code));
    }

    private void latencyExperiment(ExecutorService pool) throws Exception {
        System.out.println("=== LATENCY BENCHMARK ===");
        System.out.println("threads=" + THREADS + ", calls per algorithm per round=" + (THREADS * CALLS_PER_THREAD)
                + ", clients=" + CLIENTS + ", limit=" + LIMIT + ", rounds=" + ROUNDS);

        List<Algo> algos = List.of(
                new Algo("naive (GET+SET, not atomic)", "naive:" + PREFIX + "*",
                        id -> naive.isAllowed(id, LIMIT, 600)),
                new Algo("fixed window (Lua)", "fixed:" + PREFIX + "*",
                        id -> fixed.isAllowed(id, LIMIT, 600)),
                new Algo("token bucket (Lua)", "bucket:" + PREFIX + "*",
                        id -> bucket.isAllowed(id, LIMIT, 1000.0)),
                new Algo("sliding window log (Lua)", "swlog:" + PREFIX + "*",
                        id -> log.isAllowed(id, LIMIT, 600_000L)),
                new Algo("sliding window counter (Lua)", "swc:" + PREFIX + "*",
                        id -> counter.isAllowed(id, LIMIT, 600_000L)));

        Map<String, List<Row>> results = new LinkedHashMap<>();
        for (Algo a : algos) {
            results.put(a.name(), new ArrayList<>());
        }

        for (int round = 0; round < ROUNDS; round++) {
            System.out.println("  round " + (round + 1) + " of " + ROUNDS);
            for (int k = 0; k < algos.size(); k++) {
                Algo a = algos.get((k + round) % algos.size());
                System.out.println("    measuring: " + a.name());
                results.get(a.name()).add(measure(pool, a));
            }
        }

        System.out.println();
        System.out.println("Throughput per round (ops/s); the order of algorithms was rotated each round");
        System.out.println("| Algorithm | Round 1 | Round 2 | Round 3 |");
        System.out.println("|---|---:|---:|---:|");
        for (Map.Entry<String, List<Row>> e : results.entrySet()) {
            List<Row> rs = e.getValue();
            System.out.println(String.format(Locale.ROOT, "| %s | %.0f | %.0f | %.0f |",
                    e.getKey(), rs.get(0).opsPerSec(), rs.get(1).opsPerSec(), rs.get(2).opsPerSec()));
        }

        System.out.println();
        System.out.println("Median round per algorithm (by throughput)");
        System.out.println("| Algorithm | Throughput (ops/s) | p50 (ms) | p95 (ms) | p99 (ms) |");
        System.out.println("|---|---:|---:|---:|---:|");
        for (Map.Entry<String, List<Row>> e : results.entrySet()) {
            List<Row> sorted = new ArrayList<>(e.getValue());
            sorted.sort(Comparator.comparingDouble(Row::opsPerSec));
            Row m = sorted.get(sorted.size() / 2);
            System.out.println(String.format(Locale.ROOT, "| %s | %.0f | %.2f | %.2f | %.2f |",
                    e.getKey(), m.opsPerSec(), m.p50(), m.p95(), m.p99()));
        }
        System.out.println("=== DONE ===");
    }

    private Row measure(ExecutorService pool, Algo a) throws Exception {
        deleteKeys(a.keyPattern());
        runPhase(pool, a.call(), WARMUP_PER_THREAD);

        long start = System.nanoTime();
        long[][] lat = runPhase(pool, a.call(), CALLS_PER_THREAD);
        long wallNanos = System.nanoTime() - start;

        long[] merged = new long[THREADS * CALLS_PER_THREAD];
        int pos = 0;
        for (long[] t : lat) {
            System.arraycopy(t, 0, merged, pos, t.length);
            pos += t.length;
        }
        Arrays.sort(merged);

        double ops = merged.length / (wallNanos / 1_000_000_000.0);
        Row row = new Row(a.name(), merged.length, ops,
                percentile(merged, 0.50), percentile(merged, 0.95), percentile(merged, 0.99));
        deleteKeys(a.keyPattern());
        return row;
    }

    private long[][] runPhase(ExecutorService pool, Call call, int perThread) throws Exception {
        List<Future<long[]>> futures = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            final int thread = t;
            futures.add(pool.submit(() -> {
                long[] lat = new long[perThread];
                for (int i = 0; i < perThread; i++) {
                    String id = PREFIX + ((thread * perThread + i) % CLIENTS);
                    long s = System.nanoTime();
                    call.allowed(id);
                    lat[i] = System.nanoTime() - s;
                }
                return lat;
            }));
        }
        long[][] all = new long[THREADS][];
        for (int t = 0; t < THREADS; t++) {
            all[t] = futures.get(t).get();
        }
        return all;
    }

    private double percentile(long[] sorted, double p) {
        int index = Math.min(sorted.length - 1, (int) (sorted.length * p));
        return sorted[index] / 1_000_000.0;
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