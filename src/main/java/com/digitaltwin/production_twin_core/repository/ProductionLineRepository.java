package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.ProductionLine; // Виправлений імпорт
import com.digitaltwin.production_twin_core.entity.LineStatus;     // Виправлений імпорт
import java.util.List;
import java.util.UUID;

@Repository
public interface ProductionLineRepository extends JpaRepository<ProductionLine, UUID> {
    // Spring сам напише SQL запит: SELECT * FROM production_lines WHERE current_status = ?
    List<ProductionLine> findByCurrentStatus(LineStatus status);
}