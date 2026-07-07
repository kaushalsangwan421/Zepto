package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer sku;

    @Column(nullable = false)
    private int quantity;

    /** Price captured at order time — must not float with later catalog price changes. */
    @Column(nullable = false)
    private double priceAtOrder;
}
