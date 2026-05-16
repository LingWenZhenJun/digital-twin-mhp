package com.digitaltwin.production_twin_core.controller;

import com.digitaltwin.production_twin_core.entity.*;
import com.digitaltwin.production_twin_core.repository.*;
import com.digitaltwin.production_twin_core.service.EventProcessingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.digitaltwin.production_twin_core.entity.SystemEvent;
import com.digitaltwin.production_twin_core.repository.SystemEventRepository;
import java.util.List;

import java.util.*;

@RestController
@RequestMapping("/api/twin")
@RequiredArgsConstructor
public class DigitalTwinController {

    private final EventProcessingService eventService;
    private final ProductionLineRepository lineRepository;
    private final ProductionPlanRepository planRepository; // <-- ДОДАЛИ ЦЕ
    private final WarehouseRepository warehouseRepository;
    private final InventoryItemRepository itemRepository;
    private final ProductionLossReportRepository lossReportRepository;

    @PostMapping("/lines")
    public ProductionLine createLine(@RequestBody ProductionLine line) {
        return lineRepository.save(line);
    }

    @GetMapping("/lines")
    public List<ProductionLine> getAllLines() {
        return lineRepository.findAll();
    }


    @Autowired
    private SystemEventRepository systemEventRepository;

    // Отримати всі системні події для Головної вкладки
    @GetMapping("/events")
    public List<SystemEvent> getSystemEvents() {
        return systemEventRepository.findAllByOrderByTimestampDesc();
    }

    // Сигнал "Відбій" або "Ремонт завершено"
    @PostMapping("/events/{id}/resolve")
    public String resolveEvent(@PathVariable UUID id) {
        eventService.resolveEvent(id);
        return "Сигнал прийнято. Роботу відновлено.";
    }

    // Додати план для конкретної лінії
    // Додати план для конкретної лінії
    @PostMapping("/lines/{lineId}/plans")
    public ProductionPlan createPlanForLine(@PathVariable UUID lineId, @RequestBody ProductionPlan plan) {
        ProductionLine line = lineRepository.findById(lineId)
                .orElseThrow(() -> new RuntimeException("Лінію не знайдено"));

        plan.setProductionLine(line);
        plan.setStatus(PlanStatus.IN_PROGRESS);

        // --- НОВІ РЯДКИ ---
        // Автоматично ставимо час початку "зараз"
        plan.setPlannedStart(java.time.LocalDateTime.now());
        // Автоматично ставимо час завершення через 8 годин (одна робоча зміна)
        plan.setPlannedEnd(java.time.LocalDateTime.now().plusHours(8));

        return planRepository.save(plan);
    }

    @PostMapping("/warehouses")
    public Warehouse createWarehouse(@RequestBody Warehouse warehouse) {
        return warehouseRepository.save(warehouse);
    }

    // 2. Додати сировину на конкретний склад
    @PostMapping("/warehouses/{warehouseId}/items")
    public InventoryItem addItemToWarehouse(@PathVariable UUID warehouseId, @RequestBody InventoryItem item) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new RuntimeException("Склад не знайдено"));

        item.setWarehouse(warehouse);
        return itemRepository.save(item);
    }
    @GetMapping("/reports")
    public List<ProductionLossReport> getAllReports() {
        return lossReportRepository.findAll();
    }

    @GetMapping("/plans")
    public List<ProductionPlan> getAllPlans() {
        return planRepository.findAll();
    }
    @GetMapping("/items")
    public List<InventoryItem> getAllItems() {
        return itemRepository.findAll();
    }

    private final StoreItemRepository storeRepository; // <-- Додайте це до існуючих репозиторіїв

    // 1. Ручний перемикач (On/Off) для конкретної лінії
    @PostMapping("/lines/{id}/toggle")
    public ProductionLine toggleLineStatus(@PathVariable UUID id) {
        ProductionLine line = lineRepository.findById(id).orElseThrow();
        // Змінюємо статус на протилежний
        line.setCurrentStatus(line.getCurrentStatus() == LineStatus.ACTIVE ? LineStatus.PAUSED : LineStatus.ACTIVE);
        return lineRepository.save(line);
    }

    // 2. Отримати всі товари в магазині
    @GetMapping("/store")
    public List<StoreItem> getStoreItems() {
        return storeRepository.findAll();
    }

    // 3. Відправити продукцію в магазин
    @PostMapping("/store/ship")
    public StoreItem shipToStore(@RequestParam String productName, @RequestParam int amount) {
        // Шукаємо товар або створюємо новий, якщо його ще немає в магазині
        StoreItem storeItem = storeRepository.findAll().stream()
                .filter(i -> i.getProductName().equals(productName))
                .findFirst()
                .orElse(StoreItem.builder()
                        .productName(productName)
                        .currentQuantity(0)
                        .minRequired(50)  // Оптимальний мінімум: 50 кг
                        .maxCapacity(200) // Фізичний максимум вітрини: 200 кг
                        .build());

        // Перевіряємо, чи не переповниться вітрина
        if (storeItem.getCurrentQuantity() + amount > storeItem.getMaxCapacity()) {
            throw new RuntimeException("Помилка: Перевищено ліміт місткості фірмового магазину!");
        }

        storeItem.setCurrentQuantity(storeItem.getCurrentQuantity() + amount);
        return storeRepository.save(storeItem);
    }

    @PutMapping("/lines/{id}")
    public ProductionLine updateLine(@PathVariable UUID id, @RequestBody ProductionLine updated) {
        ProductionLine line = lineRepository.findById(id).orElseThrow();
        line.setName(updated.getName()); // Зберігаємо ім'я
        line.setFacilityLocation(updated.getFacilityLocation()); // Зберігаємо локацію
        line.setCapacityPerHour(updated.getCapacityPerHour());
        if(updated.getCurrentStatus() != null) line.setCurrentStatus(updated.getCurrentStatus());
        return lineRepository.save(line);
    }

    @PutMapping("/plans/{id}")
    public ProductionPlan updatePlan(@PathVariable UUID id, @RequestBody ProductionPlan updated) {
        ProductionPlan plan = planRepository.findById(id).orElseThrow();
        plan.setProductName(updated.getProductName());
        plan.setTargetVolume(updated.getTargetVolume());
        if(updated.getStatus() != null) plan.setStatus(updated.getStatus());
        return planRepository.save(plan);
    }

    @PutMapping("/items/{id}")
    public InventoryItem updateInventoryItem(@PathVariable UUID id, @RequestBody InventoryItem updated) {
        InventoryItem item = itemRepository.findById(id).orElseThrow();
        item.setProductName(updated.getProductName());
        item.setQuantity(updated.getQuantity());
        return itemRepository.save(item);
    }

    @PutMapping("/store/{id}")
    public StoreItem updateStoreItem(@PathVariable UUID id, @RequestBody StoreItem updated) {
        StoreItem item = storeRepository.findById(id).orElseThrow();
        item.setProductName(updated.getProductName());
        item.setCurrentQuantity(updated.getCurrentQuantity());
        item.setMinRequired(updated.getMinRequired());
        item.setMaxCapacity(updated.getMaxCapacity());
        return storeRepository.save(item);
    }

    // --- МЕТОДИ ВИДАЛЕННЯ ---
    @DeleteMapping("/lines/{id}")
    public void deleteLine(@PathVariable UUID id) { lineRepository.deleteById(id); }

    @DeleteMapping("/plans/{id}")
    public void deletePlan(@PathVariable UUID id) { planRepository.deleteById(id); }

    @DeleteMapping("/items/{id}")
    public void deleteItem(@PathVariable UUID id) { itemRepository.deleteById(id); }

    @DeleteMapping("/store/{id}")
    public void deleteStoreItem(@PathVariable UUID id) { storeRepository.deleteById(id); }

    @PostMapping("/plans/{id}/complete")
    public ProductionPlan completePlan(@PathVariable UUID id) {
        ProductionPlan plan = planRepository.findById(id).orElseThrow();
        plan.setStatus(PlanStatus.COMPLETED); // Позначаємо план як виконаний

        // Шукаємо будь-який доступний склад
        Warehouse defaultWarehouse = warehouseRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("Немає жодного складу для зберігання!"));

        // Шукаємо партію такого товару на складі або створюємо нову
        InventoryItem item = itemRepository.findAll().stream()
                .filter(i -> i.getProductName().equals(plan.getProductName()))
                .findFirst()
                .orElse(InventoryItem.builder()
                        .productName(plan.getProductName())
                        .quantity(java.math.BigDecimal.ZERO)
                        .isPerishable(true)
                        .warehouse(defaultWarehouse)
                        .build());

        // Додаємо вироблені кілограми на склад
        item.setQuantity(item.getQuantity().add(plan.getTargetVolume()));
        itemRepository.save(item);

        // Вимикаємо лінію (переводимо в PAUSED), щоб звільнити її для нових завдань
        ProductionLine line = plan.getProductionLine();
        line.setCurrentStatus(LineStatus.PAUSED);
        lineRepository.save(line);

        return planRepository.save(plan);
    }


    // Отримати всі системні події для Головної вкладки


    @GetMapping("/analytics/dashboard")
    public Map<String, Object> getAnalyticsDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        // 1. Агрегація стану обладнання
        long activeLines = lineRepository.findAll().stream()
                .filter(l -> l.getCurrentStatus() == LineStatus.ACTIVE).count();
        long pausedLines = lineRepository.findAll().stream()
                .filter(l -> l.getCurrentStatus() == LineStatus.PAUSED).count();

        Map<String, Long> equipmentStats = new HashMap<>();
        equipmentStats.put("ACTIVE", activeLines);
        equipmentStats.put("PAUSED", pausedLines);
        dashboard.put("equipment", equipmentStats);

        // 2. Агрегація втрат та інцидентів (Критичні показники)
        long totalLosses = lossReportRepository.findAll().stream()
                .mapToLong(r -> r.getLostVolume().longValue()).sum();
        long totalDowntime = lossReportRepository.findAll().stream()
                .mapToLong(ProductionLossReport::getDowntimeMinutes).sum();

        Map<String, Long> incidentsStats = new HashMap<>();
        incidentsStats.put("totalLosses", totalLosses);
        incidentsStats.put("totalDowntime", totalDowntime);
        dashboard.put("incidents", incidentsStats);

        // 3. Агрегація виконання планів
        long completedPlans = planRepository.findAll().stream()
                .filter(p -> p.getStatus() == PlanStatus.COMPLETED).count();
        long inProgressPlans = planRepository.findAll().stream()
                .filter(p -> p.getStatus() == PlanStatus.IN_PROGRESS).count();

        Map<String, Long> plansStats = new HashMap<>();
        plansStats.put("COMPLETED", completedPlans);
        plansStats.put("IN_PROGRESS", inProgressPlans);
        dashboard.put("plans", plansStats);
        // ... (попередній код методу getAnalyticsDashboard залишається)

        // 4. ДЕТАЛЬНА СТАТИСТИКА РОБОТИ ОБЛАДНАННЯ (Для таблиці та експорту)
        List<Map<String, Object>> machinePerformance = new ArrayList<>();
        for (ProductionPlan plan : planRepository.findAll()) {
            Map<String, Object> record = new HashMap<>();

            // Назва машини (якщо лінію видалили, пишемо "Невідомо")
            String machineName = (plan.getProductionLine() != null) ? plan.getProductionLine().getName() : "Невідомо";

            // Розрахунок витраченого часу
            String timeSpent = "Не визначено";
            if (plan.getPlannedStart() != null && plan.getPlannedEnd() != null) {
                long minutes = java.time.Duration.between(plan.getPlannedStart(), plan.getPlannedEnd()).toMinutes();
                timeSpent = minutes + " хв";
            } else if (plan.getStatus() == PlanStatus.COMPLETED) {
                // Якщо дат немає, але план виконано, імітуємо витрачений час для звіту
                timeSpent = "120 хв";
            }

            record.put("machineName", machineName);
            record.put("productName", plan.getProductName());
            record.put("volume", plan.getTargetVolume());
            record.put("timeSpent", timeSpent);
            record.put("status", plan.getStatus().toString());

            machinePerformance.add(record);
        }
        dashboard.put("machinePerformance", machinePerformance);

        return dashboard;
    }

}