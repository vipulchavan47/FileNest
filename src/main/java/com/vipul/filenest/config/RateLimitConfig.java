package com.vipul.filenest.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
@EnableScheduling
public class RateLimitConfig {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> lastAccessTime = new ConcurrentHashMap<>();

    @Value("${rate-limit.default-requests-per-minute:30}")
    private long defaultRequestsPerMinute;

    @Value("${rate-limit.login-requests-per-minute:5}")
    private long loginRequestsPerMinute;

    @Value("${rate-limit.register-requests-per-minute:3}")
    private long registerRequestsPerMinute;

    @Value("${rate-limit.bucket-expiry-minutes:10}")
    private long bucketExpiryMinutes;

    public Bucket resolveBucket(String key) {
        lastAccessTime.put(key, Instant.now());
        return buckets.computeIfAbsent(key, k -> createNewBucket(defaultRequestsPerMinute));
    }

    public Bucket resolveLoginBucket(String key) {
        lastAccessTime.put(key, Instant.now());
        return buckets.computeIfAbsent(key, k -> createNewBucket(loginRequestsPerMinute));
    }

    public Bucket resolveRegisterBucket(String key) {
        lastAccessTime.put(key, Instant.now());
        return buckets.computeIfAbsent(key, k -> createNewBucket(registerRequestsPerMinute));
    }

    private Bucket createNewBucket(long capacity) {
        Bandwidth limit = Bandwidth.classic(capacity, Refill.greedy(capacity, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }

    @Scheduled(fixedRate = 300000)
    public void cleanupExpiredBuckets() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(bucketExpiryMinutes));
        lastAccessTime.entrySet().removeIf(entry -> {
            if (entry.getValue().isBefore(cutoff)) {
                buckets.remove(entry.getKey());
                return true;
            }
            return false;
        });
    }
}
