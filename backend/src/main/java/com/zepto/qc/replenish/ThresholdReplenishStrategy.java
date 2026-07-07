package com.zepto.qc.replenish;

import com.zepto.qc.inventory.InventoryManager;
import com.zepto.qc.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;


@Component("thresholdReplenishStrategy")
@RequiredArgsConstructor
public class ThresholdReplenishStrategy implements ReplenishStrategy {

    private static final int RESTOCK_QTY = 100;

    @Override
    public void replenish(InventoryManager mgr, long darkStoreId, Map<Integer, Integer> items) {
        for (Integer sku : items.keySet()) {
            Product placeholder = Product.builder().sku(sku).name("restock-" + sku).price(0).build();
            mgr.addStock(sku, RESTOCK_QTY, darkStoreId, placeholder);
        }
    }
}
