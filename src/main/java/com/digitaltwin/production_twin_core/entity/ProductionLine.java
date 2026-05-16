package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "production_lines")
@Data // Lombok: генерує Getters, Setters, toString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Додаємо ручні сетери, щоб Spring міг записати дані з JSON
    @Column(nullable = false)
    private String name;

    @Column(name = "facility_location", nullable = false)
    private String facilityLocation;

    @Column(name = "capacity_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal capacityPerHour;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status")
    private LineStatus currentStatus = LineStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

}