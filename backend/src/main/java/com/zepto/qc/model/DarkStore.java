package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * DarkStore — String name; double x, y; (InventoryManager and ReplenishStrategy
 * are attached at the service layer, not persisted directly on this row, since
 * they are behaviour objects, not data.)
 */
@Entity
@Table(name = "dark_stores")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DarkStore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private double x;

    @Column(nullable = false)
    private double y;

    /**
     * THRESHOLD or WEEKLY — selects which ReplenishStrategy bean this store uses.
     * Strategy pattern: behaviour is chosen per store, not hardcoded.
     */
    @Enumerated(EnumType.STRING)
    private ReplenishStrategyType replenishStrategyType;

    public enum ReplenishStrategyType { THRESHOLD, WEEKLY }
}
