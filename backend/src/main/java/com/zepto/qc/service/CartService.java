package com.zepto.qc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zepto.qc.dto.CartDto;
import com.zepto.qc.model.Product;
import com.zepto.qc.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CartService {

    private final StringRedisTemplate redisTemplate;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;

    private static final Duration CART_TTL = Duration.ofHours(24);

    private String key(long userId) {
        return "cart:" + userId;
    }

    public CartDto getCart(long userId) {
        String raw = redisTemplate.opsForValue().get(key(userId));
        if (raw == null) {
            return CartDto.builder().userId(userId).build();
        }
        return deserialize(raw);
    }

    public CartDto addItem(long userId, int sku, int qty) {
        CartDto cart = getCart(userId);
        cart.addItem(sku, qty);
        save(cart);
        return cart;
    }

    public double getTotal(long userId) {
        CartDto cart = getCart(userId);
        double total = 0;
        for (Map.Entry<Integer, Integer> e : cart.getItems()) {
            Product p = productRepository.findById(e.getKey()).orElse(null);
            if (p != null) total += p.getPrice() * e.getValue();
        }
        return total;
    }

    public void clearCart(long userId) {
        redisTemplate.delete(key(userId));
    }

    private void save(CartDto cart) {
        try {
            String json = objectMapper.writeValueAsString(cart);
            redisTemplate.opsForValue().set(key(cart.getUserId()), json, CART_TTL);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize cart", e);
        }
    }

    private CartDto deserialize(String raw) {
        try {
            return objectMapper.readValue(raw, CartDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize cart", e);
        }
    }
}
