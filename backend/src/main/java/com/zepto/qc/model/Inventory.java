package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;


@Entity
@Table(name = "inventory", uniqueConstraints = @UniqueConstraint(columnNames = {"dark_store_id", "sku"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dark_store_id", nullable = false)
    private Long darkStoreId;

    @Column(nullable = false)
    private Integer sku;

    @Column(nullable = false)
    private int quantity;

    /** Reorder point used by ThresholdReplenishStrategy. */
    private int reorderThreshold;

    @Version
    private long version;
}
