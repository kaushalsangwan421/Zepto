package com.zepto.qc.dto;

import lombok.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CartDto implements Serializable {

    private Long userId;

    @Builder.Default
    private Map<Integer, Integer> skuToQty = new HashMap<>(); // sku -> quantity

    public void addItem(int sku, int qty) {
        skuToQty.merge(sku, qty, Integer::sum);
        if (skuToQty.get(sku) <= 0) skuToQty.remove(sku);
    }

    public List<Map.Entry<Integer, Integer>> getItems() {
        return new ArrayList<>(skuToQty.entrySet());
    }
}
