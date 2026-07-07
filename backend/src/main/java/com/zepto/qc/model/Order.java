package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_order_idempotency", columnList = "idempotencyKey", unique = true),
        @Index(name = "idx_order_user", columnList = "user_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Long darkStoreId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "order_id")
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_delivery_partners", joinColumns = @JoinColumn(name = "order_id"))
    @Column(name = "delivery_partner_id")
    @Builder.Default
    private List<Long> deliveryPartnerIds = new ArrayList<>();

    @Column(nullable = false)
    private double total;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(unique = true, nullable = false)
    private String idempotencyKey;

    private Instant createdAt;
}
