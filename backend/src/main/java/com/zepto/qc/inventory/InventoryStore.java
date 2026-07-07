package com.zepto.qc.inventory;

import com.zepto.qc.model.Product;

import java.util.List;


public interface InventoryStore {

    void addProduct(Product p, int qty, long darkStoreId);

    void removeProduct(int sku, int qty, long darkStoreId);

    int checkStock(int sku, long darkStoreId);

    List<Product> listAllProducts(long darkStoreId);
}
