package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "warehouses")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name; // Наприклад: "Склад-холодильник №1", "Сухий склад А"

    @Column(nullable = false)
    private String location;

    @Column(name = "is_refrigerated", nullable = false)
    private Boolean isRefrigerated; // Чи є це холодильником (критично для м'яса)

    // Додаємо ручні сетери
    public void setName(String name) { this.name = name; }
    public void setLocation(String location) { this.location = location; }
    public void setIsRefrigerated(Boolean refrigerated) { isRefrigerated = refrigerated; }
}