package com.zepto.qc.model;

import jakarta.persistence.*;
import lombok.*;


@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {

    @Id
    private Integer sku;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private double price;

    private String category;

    private String imageUrl;
}
