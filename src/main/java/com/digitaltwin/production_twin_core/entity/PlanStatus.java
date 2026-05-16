package com.digitaltwin.production_twin_core.entity;

public enum PlanStatus {
    PLANNED,      // Заплановано
    IN_PROGRESS,  // Виконується
    DELAYED,      // Відстає від графіку (через тривогу/поламку)
    COMPLETED     // Виконано
}