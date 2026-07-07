package com.zepto.qc.service;

import com.zepto.qc.concurrency.DistributedLockService;
import com.zepto.qc.inventory.InventoryManager;
import com.zepto.qc.kafka.ReplenishEventProducer;
import com.zepto.qc.model.Inventory;
import com.zepto.qc.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.Map;


@Service
@RequiredArgsConstructor
public class InventoryService {

    private final DistributedLockService lockService;
    private final InventoryManager inventoryManager;
    private final InventoryRepository inventoryRepository;
    private final ReplenishEventProducer replenishEventProducer;

    private static final int MAX_RETRIES = 3;

    public void deductStock(long darkStoreId, int sku, int qty) {
        String lockKey = "lock:inventory:%d:%d".formatted(darkStoreId, sku);

        lockService.runWithLock(lockKey, () -> {
            deductWithOptimisticRetry(darkStoreId, sku, qty);
            return null;
        });

        checkAndTriggerReplenish(darkStoreId, sku);
    }

    private void deductWithOptimisticRetry(long darkStoreId, int sku, int qty) {
        int attempt = 0;
        while (true) {
            try {
                inventoryManager.removeStock(sku, qty, darkStoreId);
                return;
            } catch (OptimisticLockingFailureException e) {
                attempt++;
                if (attempt >= MAX_RETRIES) throw e;
                // brief backoff; the Redis lock means this branch is rarely hit at all
                try { Thread.sleep(20L * attempt); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private void checkAndTriggerReplenish(long darkStoreId, int sku) {
        Inventory inv = inventoryRepository.findByDarkStoreIdAndSku(darkStoreId, sku).orElse(null);
        if (inv != null && inv.getQuantity() <= inv.getReorderThreshold()) {
            replenishEventProducer.publishTrigger(darkStoreId, Map.of(sku, 1));
        }
    }
}
