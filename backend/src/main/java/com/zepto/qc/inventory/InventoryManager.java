package com.zepto.qc.inventory;

import com.zepto.qc.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryManager {

    private final InventoryStore store;

    @CacheEvict(value = "catalog", key = "#darkStoreId")
    public void addStock(int sku, int qty, long darkStoreId, Product product) {
        store.addProduct(product, qty, darkStoreId);
    }

    @CacheEvict(value = "catalog", key = "#darkStoreId")
    public void removeStock(int sku, int qty, long darkStoreId) {
        store.removeProduct(sku, qty, darkStoreId);
    }

    public int checkStock(int sku, long darkStoreId) {
        return store.checkStock(sku, darkStoreId);
    }

    @Cacheable(value = "catalog", key = "#darkStoreId")
    public List<Product> getAvailableProducts(long darkStoreId) {
        return store.listAllProducts(darkStoreId);
    }
}
