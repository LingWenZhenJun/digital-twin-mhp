package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.ProductionLossReport;

import java.util.UUID;

@Repository
public interface ProductionLossReportRepository extends JpaRepository<ProductionLossReport, UUID> {
}