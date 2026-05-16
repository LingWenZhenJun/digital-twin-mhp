package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.SystemEvent;
import java.util.UUID;
import java.util.List;

@Repository
public interface SystemEventRepository extends JpaRepository<SystemEvent, UUID> {
    // Метод для отримання останніх подій (нові зверху)
    List<SystemEvent> findAllByOrderByTimestampDesc();
}