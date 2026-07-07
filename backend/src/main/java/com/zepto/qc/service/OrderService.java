package com.zepto.qc.service;

import com.zepto.qc.concurrency.IdempotencyService;
import com.zepto.qc.dto.CartDto;
import com.zepto.qc.dto.PlaceOrderRequest;
import com.zepto.qc.exception.DuplicateOrderException;
import com.zepto.qc.kafka.OrderEventProducer;
import com.zepto.qc.kafka.events.OrderPlacedEvent;
import com.zepto.qc.model.*;
import com.zepto.qc.repository.OrderRepository;
import com.zepto.qc.repository.ProductRepository;
import com.zepto.qc.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;


@Service
@RequiredArgsConstructor
public class OrderService {

    private final IdempotencyService idempotencyService;
    private final InventoryService inventoryService;
    private final OrderEventProducer orderEventProducer;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CartService cartService;

    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {
        if (!idempotencyService.tryMarkProcessing(request.getIdempotencyKey())) {
            return orderRepository.findByIdempotencyKey(request.getIdempotencyKey())
                    .orElseThrow(() -> new DuplicateOrderException(request.getIdempotencyKey()));
        }

        try {
            User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown user: " + request.getUserId()));

            CartDto cart = cartService.getCart(request.getUserId());

            double total = 0;
            Order order = Order.builder()
                    .user(user)
                    .darkStoreId(request.getDarkStoreId())
                    .status(OrderStatus.CREATED)
                    .idempotencyKey(request.getIdempotencyKey())
                    .createdAt(Instant.now())
                    .build();

            for (Map.Entry<Integer, Integer> entry : cart.getItems()) {
                int sku = entry.getKey();
                int qty = entry.getValue();

                // Throws InsufficientStockException if unavailable; propagates and
                // rolls back the whole transaction (no partial orders).
                inventoryService.deductStock(request.getDarkStoreId(), sku, qty);

                Product product = productRepository.findById(sku)
                        .orElseThrow(() -> new IllegalArgumentException("Unknown sku: " + sku));

                order.getItems().add(OrderItem.builder()
                        .sku(sku)
                        .quantity(qty)
                        .priceAtOrder(product.getPrice())
                        .build());

                total += product.getPrice() * qty;
            }

            order.setTotal(total);
            order.setStatus(OrderStatus.CONFIRMED);
            Order saved = orderRepository.save(order);

            idempotencyService.markCompleted(request.getIdempotencyKey());

            orderEventProducer.publishOrderPlaced(OrderPlacedEvent.builder()
                    .orderId(saved.getOrderId())
                    .userId(user.getId())
                    .darkStoreId(saved.getDarkStoreId())
                    .skuToQty(cart.getSkuToQty())
                    .total(total)
                    .timestamp(System.currentTimeMillis())
                    .build());

            cartService.clearCart(request.getUserId());

            return saved;
        } catch (RuntimeException ex) {
            idempotencyService.release(request.getIdempotencyKey());
            throw ex;
        }
    }
}
