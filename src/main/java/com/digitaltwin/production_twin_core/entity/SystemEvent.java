package com.digitaltwin.production_twin_core.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "system_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private LocalDateTime timestamp;

    private String eventType; // INFO, WARNING, SUCCESS, ERROR

    @Column(length = 500)
    private String message;
}