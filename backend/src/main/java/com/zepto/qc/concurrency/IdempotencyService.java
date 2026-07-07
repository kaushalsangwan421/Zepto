package com.zepto.qc.concurrency;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Prevents double-processing of the same logical request — a double-tapped
 * "Place Order" button, a client retry after a timed-out response that
 * actually succeeded server-side, or a Kafka consumer redelivering a message
 * after a rebalance. Backed by Redis SETNX (atomic "set if not exists"),
 * which is the standard cheap way to get an at-most-once guarantee on top of
 * an at-least-once delivery/retry mechanism, without taking a DB lock for it.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final StringRedisTemplate redisTemplate;
    private static final Duration TTL = Duration.ofHours(24);

    /** Returns true the first time this key is seen; false on every repeat within the TTL. */
    public boolean tryMarkProcessing(String idempotencyKey) {
        Boolean firstTime = redisTemplate.opsForValue()
                .setIfAbsent("idem:" + idempotencyKey, "PROCESSING", TTL);
        return Boolean.TRUE.equals(firstTime);
    }

    public void markCompleted(String idempotencyKey) {
        redisTemplate.opsForValue().set("idem:" + idempotencyKey, "DONE", TTL);
    }

    public void release(String idempotencyKey) {
        redisTemplate.delete("idem:" + idempotencyKey);
    }
}
