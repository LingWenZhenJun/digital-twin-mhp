package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "real_time_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RealTimeEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_type", nullable = false)
    private String eventType; // Наприклад: AIR_RAID, FIRE

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventSeverity severity;

    private String description;

    // Зв'язок: один інцидент може впливати на конкретну лінію
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "affected_line_id")
    private ProductionLine affectedLine;

    @CreationTimestamp
    @Column(name = "event_start", nullable = false, updatable = false)
    private LocalDateTime eventStart;

    @Column(name = "event_end")
    private LocalDateTime eventEnd;

    @Column(name = "is_resolved")
    private Boolean isResolved = false;
}