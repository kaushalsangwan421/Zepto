package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;

/** <<model>> DeliveryPartner — String name; plus fields needed for real dispatch. */
@Entity
@Table(name = "delivery_partners")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DeliveryPartner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private Long currentDarkStoreId;

    @Enumerated(EnumType.STRING)
    private Status status;

    public enum Status { AVAILABLE, ON_DELIVERY, OFFLINE }
}
