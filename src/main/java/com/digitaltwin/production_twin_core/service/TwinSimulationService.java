//package com.digitaltwin.production_twin_core.service;
//
//import com.digitaltwin.production_twin_core.entity.InventoryItem;
//import com.digitaltwin.production_twin_core.entity.LineStatus;
//import com.digitaltwin.production_twin_core.entity.ProductionLine;
//import com.digitaltwin.production_twin_core.entity.SystemEvent;
//import com.digitaltwin.production_twin_core.repository.InventoryItemRepository;
//import com.digitaltwin.production_twin_core.repository.ProductionLineRepository;
//import com.digitaltwin.production_twin_core.repository.SystemEventRepository;
//import lombok.RequiredArgsConstructor;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDateTime;
//import java.util.List;
//
//@Service
//@RequiredArgsConstructor
//public class TwinSimulationService {
//
//    private final ProductionLineRepository lineRepository;
//    private final InventoryItemRepository itemRepository;
//    private final SystemEventRepository eventRepository;
//
//    private final BigDecimal MAX_WAREHOUSE_CAPACITY = BigDecimal.valueOf(1000.0);
//
//    @Scheduled(fixedRate = 4000)
//    @Transactional
//    public void simulateProductionCycle() {
//        List<ProductionLine> activeLines = lineRepository.findAll().stream()
//                .filter(l -> l.getCurrentStatus() == LineStatus.ACTIVE)
//                .toList();
//
//        if (activeLines.isEmpty()) return;
//
//        List<InventoryItem> items = itemRepository.findAll();
//        if (items.isEmpty()) return;
//
//        // Рахуємо загальний об'єм виробленого і ділимо на кількість складських позицій
//        BigDecimal totalProduced = BigDecimal.valueOf(activeLines.size() * 50.0);
//        BigDecimal producedPerItem = totalProduced.divide(BigDecimal.valueOf(items.size()), RoundingMode.HALF_UP);
//
//        boolean anyWarehouseFull = false;
//
//        // ОНОВЛЕННЯ: Проходимось по ВСІХ складах
//        for (InventoryItem warehouse : items) {
//            BigDecimal currentQty = warehouse.getQuantity() != null ? warehouse.getQuantity() : BigDecimal.ZERO;
//            BigDecimal newQty = currentQty.add(producedPerItem);
//
//            if (newQty.compareTo(MAX_WAREHOUSE_CAPACITY) >= 0) {
//                warehouse.setQuantity(MAX_WAREHOUSE_CAPACITY);
//                anyWarehouseFull = true;
//            } else {
//                warehouse.setQuantity(newQty);
//            }
//            itemRepository.save(warehouse);
//        }
//
//        // Якщо хоча б один склад заповнився — вимикаємо лінії
//        if (anyWarehouseFull) {
//            for (ProductionLine line : activeLines) {
//                line.setCurrentStatus(LineStatus.PAUSED);
//                lineRepository.save(line);
//
//                SystemEvent event = new SystemEvent();
//                event.setTimestamp(LocalDateTime.now());
//                event.setEventType("WARNING");
//                event.setMessage("🛑 Склад заповнено (1000 кг). Лінію '" + line.getName() + "' зупинено.");
//                eventRepository.save(event);
//            }
//        }
//    }
//}