package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.ProductionPlan;
import com.digitaltwin.production_twin_core.entity.ProductionLine;
import com.digitaltwin.production_twin_core.entity.PlanStatus;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProductionPlanRepository extends JpaRepository<ProductionPlan, UUID> {
    // Знайти активні плани для конкретної лінії
    List<ProductionPlan> findByProductionLineAndStatus(ProductionLine line, PlanStatus status);
}