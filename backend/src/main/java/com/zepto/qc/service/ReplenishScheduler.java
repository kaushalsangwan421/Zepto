package com.zepto.qc.service;

import com.zepto.qc.model.DarkStore;
import com.zepto.qc.model.Inventory;
import com.zepto.qc.repository.DarkStoreRepository;
import com.zepto.qc.repository.InventoryRepository;
import com.zepto.qc.replenish.ReplenishStrategy;
import com.zepto.qc.replenish.ReplenishStrategyResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class ReplenishScheduler {

    private final DarkStoreRepository darkStoreRepository;
    private final InventoryRepository inventoryRepository;
    private final ReplenishStrategyResolver strategyResolver;
    private final com.zepto.qc.inventory.InventoryManager inventoryManager;

    @Scheduled(cron = "0 0 3 * * MON") // every Monday 3 AM
    public void runWeeklyReplenishment() {
        List<DarkStore> weeklyStores = darkStoreRepository.findAll().stream()
                .filter(s -> s.getReplenishStrategyType() == DarkStore.ReplenishStrategyType.WEEKLY)
                .toList();

        for (DarkStore store : weeklyStores) {
            List<Inventory> lowStock = inventoryRepository.findByDarkStoreIdAndQuantityLessThanEqual(
                    store.getId(), Integer.MAX_VALUE); // full catalog for weekly stores
            var items = lowStock.stream()
                    .collect(Collectors.toMap(Inventory::getSku, Inventory::getQuantity));

            ReplenishStrategy strategy = strategyResolver.resolve(store);
            strategy.replenish(inventoryManager, store.getId(), items);
            log.info("Weekly replenishment complete for darkStoreId={}", store.getId());
        }
    }
}
