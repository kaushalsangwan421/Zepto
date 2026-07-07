package com.zepto.qc.controller;

import com.zepto.qc.dto.CartDto;
import com.zepto.qc.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/{userId}/cart")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CartController {

    private final CartService cartService;

    @GetMapping
    public CartDto getCart(@PathVariable long userId) {
        return cartService.getCart(userId);
    }

    @PostMapping("/items")
    public CartDto addItem(@PathVariable long userId, @RequestBody Map<String, Integer> body) {
        int sku = body.get("sku");
        int qty = body.getOrDefault("qty", 1);
        return cartService.addItem(userId, sku, qty);
    }

    @GetMapping("/total")
    public Map<String, Double> getTotal(@PathVariable long userId) {
        return Map.of("total", cartService.getTotal(userId));
    }
}
