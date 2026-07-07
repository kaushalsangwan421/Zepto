package com.zepto.qc.factory;

import com.zepto.qc.model.Product;
import org.springframework.stereotype.Component;


@Component
public class ProductFactory {

    public Product createProduct(int sku, String name, double price, String category, String imageUrl) {
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative for sku=" + sku);
        }
        return Product.builder()
                .sku(sku)
                .name(name)
                .price(price)
                .category(category)
                .imageUrl(imageUrl)
                .build();
    }
}
