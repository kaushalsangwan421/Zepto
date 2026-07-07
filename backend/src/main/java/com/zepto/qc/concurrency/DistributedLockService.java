package com.zepto.qc.concurrency;

import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Wraps Redisson distributed locks so nobody in the codebase calls
 * RedissonClient directly and gets the try/finally wrong.
 *
 * Why a distributed lock and not just `synchronized`: this service runs as
 * N replicas behind a load balancer. `synchronized` only protects against
 * two threads *inside the same JVM* racing on the same store+SKU — it does
 * nothing to stop replica A and replica B from both reading qty=1 and both
 * deciding they can sell it. A Redis-based lock is visible to every replica,
 * so it's the only correct place to serialize "decrement stock for
 * (darkStoreId, sku)" cluster-wide.
 *
 * Lock key granularity is deliberately fine (per store+sku, not global or
 * per-store) — locking the whole store while one SKU is being decremented
 * would serialize unrelated checkouts and tank throughput for no reason.
 */
@Service
@RequiredArgsConstructor
public class DistributedLockService {

    private final RedissonClient redissonClient;

    private static final long WAIT_TIME_SECONDS = 3;
    private static final long LEASE_TIME_SECONDS = 5; // auto-release if the holder crashes

    public <T> T runWithLock(String lockKey, Supplier<T> action) {
        RLock lock = redissonClient.getLock(lockKey);
        boolean acquired = false;
        try {
            acquired = lock.tryLock(WAIT_TIME_SECONDS, LEASE_TIME_SECONDS, TimeUnit.SECONDS);
            if (!acquired) {
                throw new LockAcquisitionException("Could not acquire lock: " + lockKey);
            }
            return action.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException("Interrupted while acquiring lock: " + lockKey);
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    public static class LockAcquisitionException extends RuntimeException {
        public LockAcquisitionException(String msg) { super(msg); }
    }
}
