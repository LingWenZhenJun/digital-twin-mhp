package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "inventory_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "product_name", nullable = false)
    private String productName; // Наприклад: "Сире м'ясо (заготовка)"

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal quantity; // Кількість (кг)

    @Column(name = "is_perishable", nullable = false)
    private Boolean isPerishable; // Чи швидко псується (якщо так - потрібен холодильник)

    // Зв'язок: на якому складі зараз знаходиться ця партія
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @CreationTimestamp
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    // Ручні сетери
    public void setProductName(String productName) { this.productName = productName; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public void setIsPerishable(Boolean perishable) { isPerishable = perishable; }
    public void setWarehouse(Warehouse warehouse) { this.warehouse = warehouse; }
}