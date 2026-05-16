package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "store_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private Integer currentQuantity; // Скільки зараз на вітрині

    @Column(nullable = false)
    private Integer minRequired; // Мінімум (щоб не було порожньо)

    @Column(nullable = false)
    private Integer maxCapacity; // Максимум (щоб не переповнювати склад магазину)
}