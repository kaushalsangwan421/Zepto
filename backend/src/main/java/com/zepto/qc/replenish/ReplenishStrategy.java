package com.zepto.qc.replenish;

import com.zepto.qc.inventory.InventoryManager;

import java.util.Map;


public interface ReplenishStrategy {
    void replenish(InventoryManager mgr, long darkStoreId, Map<Integer, Integer> items);
}
