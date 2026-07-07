package com.zepto.qc.controller;

import com.zepto.qc.inventory.InventoryManager;
import com.zepto.qc.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/darkstores/{darkStoreId}/products")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ProductController {

    private final InventoryManager inventoryManager;

    @GetMapping
    public List<Product> listAvailableProducts(@PathVariable long darkStoreId) {
        return inventoryManager.getAvailableProducts(darkStoreId);
    }

    @GetMapping("/{sku}/stock")
    public int checkStock(@PathVariable long darkStoreId, @PathVariable int sku) {
        return inventoryManager.checkStock(sku, darkStoreId);
    }
}
