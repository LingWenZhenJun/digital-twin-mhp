package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "production_loss_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductionLossReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Зв'язок з інцидентом (через що сталися втрати)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private RealTimeEvent event;

    // Зв'язок з лінією (де саме сталися втрати)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "line_id", nullable = false)
    private ProductionLine productionLine;

    @Column(name = "downtime_minutes", nullable = false)
    private Long downtimeMinutes;

    @Column(name = "lost_volume", nullable = false, precision = 15, scale = 2)
    private BigDecimal lostVolume;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
