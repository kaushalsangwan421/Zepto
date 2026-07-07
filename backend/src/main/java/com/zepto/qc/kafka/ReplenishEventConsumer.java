package com.zepto.qc.kafka;

import com.zepto.qc.kafka.events.ReplenishTriggerEvent;
import com.zepto.qc.model.DarkStore;
import com.zepto.qc.repository.DarkStoreRepository;
import com.zepto.qc.inventory.InventoryManager;
import com.zepto.qc.replenish.ReplenishStrategy;
import com.zepto.qc.replenish.ReplenishStrategyResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReplenishEventConsumer {

    private final DarkStoreRepository darkStoreRepository;
    private final ReplenishStrategyResolver strategyResolver;
    private final InventoryManager inventoryManager;

    @KafkaListener(topics = "${app.kafka.topic.replenish-trigger}", groupId = "replenish-group")
    public void onReplenishTrigger(ReplenishTriggerEvent event) {
        DarkStore store = darkStoreRepository.findById(event.getDarkStoreId()).orElse(null);
        if (store == null) {
            log.warn("Replenish trigger for unknown darkStoreId={}", event.getDarkStoreId());
            return;
        }
        ReplenishStrategy strategy = strategyResolver.resolve(store);
        strategy.replenish(inventoryManager, store.getId(), event.getSkuToQty());
        log.info("Replenished darkStoreId={} items={} via {}", store.getId(), event.getSkuToQty(),
                strategy.getClass().getSimpleName());
    }
}
