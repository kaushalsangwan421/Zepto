package com.zepto.qc.inventory;

import com.zepto.qc.exception.InsufficientStockException;
import com.zepto.qc.model.Inventory;
import com.zepto.qc.model.Product;
import com.zepto.qc.repository.InventoryRepository;
import com.zepto.qc.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Repository
@RequiredArgsConstructor
public class DBInventoryStore implements InventoryStore {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    @Transactional
    public void addProduct(Product p, int qty, long darkStoreId) {
        productRepository.save(p);
        Inventory inv = inventoryRepository.findByDarkStoreIdAndSku(darkStoreId, p.getSku())
                .orElseGet(() -> Inventory.builder()
                        .darkStoreId(darkStoreId)
                        .sku(p.getSku())
                        .quantity(0)
                        .reorderThreshold(10)
                        .build());
        inv.setQuantity(inv.getQuantity() + qty);
        inventoryRepository.save(inv);
    }

    @Override
    @Transactional
    public void removeProduct(int sku, int qty, long darkStoreId) {
        Inventory inv = inventoryRepository.findForUpdate(darkStoreId, sku)
                .orElseThrow(() -> new InsufficientStockException(sku, darkStoreId));
        if (inv.getQuantity() < qty) {
            throw new InsufficientStockException(sku, darkStoreId);
        }
        inv.setQuantity(inv.getQuantity() - qty);
        inventoryRepository.save(inv);
    }

    @Override
    public int checkStock(int sku, long darkStoreId) {
        return inventoryRepository.findByDarkStoreIdAndSku(darkStoreId, sku)
                .map(Inventory::getQuantity)
                .orElse(0);
    }

    @Override
    public List<Product> listAllProducts(long darkStoreId) {
        List<Inventory> rows = inventoryRepository.findByDarkStoreId(darkStoreId);
        return rows.stream()
                .map(i -> productRepository.findById(i.getSku()).orElse(null))
                .filter(p -> p != null)
                .toList();
    }
}
