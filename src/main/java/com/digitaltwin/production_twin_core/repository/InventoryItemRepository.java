package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.InventoryItem;
import com.digitaltwin.production_twin_core.entity.Warehouse;

import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {
    // Знайти всю сировину на конкретному складі
    List<InventoryItem> findByWarehouse(Warehouse warehouse);
}