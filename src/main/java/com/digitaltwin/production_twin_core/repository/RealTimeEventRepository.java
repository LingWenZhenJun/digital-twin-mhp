package com.digitaltwin.production_twin_core.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.digitaltwin.production_twin_core.entity.RealTimeEvent; // Виправлений імпорт
import java.util.List;
import java.util.UUID;

@Repository
public interface RealTimeEventRepository extends JpaRepository<RealTimeEvent, UUID> {
    // Знайти всі невирішені інциденти
    List<RealTimeEvent> findByIsResolvedFalse();
}