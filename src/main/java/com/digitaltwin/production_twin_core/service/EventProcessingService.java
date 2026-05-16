package com.digitaltwin.production_twin_core.service;

import com.digitaltwin.production_twin_core.entity.*;
import com.digitaltwin.production_twin_core.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventProcessingService {

    private final RealTimeEventRepository eventRepository;
    private final ProductionLineRepository lineRepository;
    private final ProductionPlanRepository planRepository;
    // [НОВЕ] Підключаємо репозиторій звітів
    private final ProductionLossReportRepository lossReportRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryItemRepository itemRepository;

    @Transactional
    public RealTimeEvent handleNewEvent(RealTimeEvent event) {
        log.info("⚡ Отримано новий сигнал: {} (Рівень: {})", event.getEventType(), event.getSeverity());
        RealTimeEvent savedEvent = eventRepository.save(event);

        if ("AIR_RAID".equalsIgnoreCase(event.getEventType()) && event.getSeverity() == EventSeverity.CRITICAL) {
            log.warn("🚨 ГЛОБАЛЬНА ПОДІЯ: Повітряна тривога. Зупинка ліній...");
            stopAllActiveLines();

            // [НОВЕ] Екстрена логістика! Рятуємо сировину
            rescuePerishableInventory();

        } else if (event.getAffectedLine() != null) {
            log.warn("🔧 ЛОКАЛЬНА ПОДІЯ: Інцидент на лінії ID: {}", event.getAffectedLine().getId());
            stopSpecificLine(event.getAffectedLine().getId());
        }

        return savedEvent;
    }

    private void stopAllActiveLines() {
        List<ProductionLine> activeLines = lineRepository.findByCurrentStatus(LineStatus.ACTIVE);
        for (ProductionLine line : activeLines) {
            line.setCurrentStatus(LineStatus.PAUSED);
            log.info("⏸️ Лінію '{}' призупинено.", line.getName());
            delayActivePlansForLine(line);
        }
        lineRepository.saveAll(activeLines);
    }

    private void stopSpecificLine(UUID lineId) {
        lineRepository.findById(lineId).ifPresent(line -> {
            line.setCurrentStatus(LineStatus.OFFLINE);
            lineRepository.save(line);
            log.info("❌ Лінію '{}' переведено в статус OFFLINE.", line.getName());
            delayActivePlansForLine(line);
        });
    }

    private void delayActivePlansForLine(ProductionLine line) {
        List<ProductionPlan> activePlans = planRepository.findByProductionLineAndStatus(line, PlanStatus.IN_PROGRESS);
        for (ProductionPlan plan : activePlans) {
            plan.setStatus(PlanStatus.DELAYED);
            log.warn("⚠️ План виготовлення '{}' ЗІРВАНО! Статус DELAYED.", plan.getProductName());
        }
        planRepository.saveAll(activePlans);
    }

    @Transactional
    public void resolveEvent(UUID eventId) {
        eventRepository.findById(eventId).ifPresent(event -> {
            event.setIsResolved(true);
            event.setEventEnd(LocalDateTime.now());
            RealTimeEvent resolvedEvent = eventRepository.save(event); // Зберігаємо і беремо оновлений об'єкт

            log.info("🟢 Інцидент '{}' вирішено. Аналізуємо втрати...", resolvedEvent.getEventType());

            // [ОНОВЛЕНО] Тепер передаємо саму подію (resolvedEvent), щоб порахувати час
            if ("AIR_RAID".equalsIgnoreCase(resolvedEvent.getEventType()) && resolvedEvent.getSeverity() == EventSeverity.CRITICAL) {
                resumeAllPausedLines(resolvedEvent);
            } else if (resolvedEvent.getAffectedLine() != null) {
                resumeSpecificLine(resolvedEvent.getAffectedLine().getId(), resolvedEvent);
            }
        });
    }

    private void resumeAllPausedLines(RealTimeEvent event) {
        List<ProductionLine> pausedLines = lineRepository.findByCurrentStatus(LineStatus.PAUSED);
        for (ProductionLine line : pausedLines) {
            line.setCurrentStatus(LineStatus.ACTIVE);
            log.info("▶️ Роботу лінії '{}' відновлено.", line.getName());
            resumeDelayedPlansForLine(line);

            // [НОВЕ] Рахуємо втрати
            calculateAndSaveLosses(event, line);
        }
        lineRepository.saveAll(pausedLines);
    }

    private void resumeSpecificLine(UUID lineId, RealTimeEvent event) {
        lineRepository.findById(lineId).ifPresent(line -> {
            line.setCurrentStatus(LineStatus.ACTIVE);
            lineRepository.save(line);
            log.info("▶️ Лінію '{}' відремонтовано.", line.getName());
            resumeDelayedPlansForLine(line);

            // [НОВЕ] Рахуємо втрати
            calculateAndSaveLosses(event, line);
        });
    }

    private void resumeDelayedPlansForLine(ProductionLine line) {
        List<ProductionPlan> delayedPlans = planRepository.findByProductionLineAndStatus(line, PlanStatus.DELAYED);
        for (ProductionPlan plan : delayedPlans) {
            plan.setStatus(PlanStatus.IN_PROGRESS);
            log.info("🔄 План виготовлення '{}' повернено в роботу.", plan.getProductName());
        }
        planRepository.saveAll(delayedPlans);
    }

    // --- НОВИЙ АНАЛІТИЧНИЙ МОДУЛЬ ---
    private void calculateAndSaveLosses(RealTimeEvent event, ProductionLine line) {
        // 1. Рахуємо хвилини простою
        long minutesDown = Duration.between(event.getEventStart(), event.getEventEnd()).toMinutes();
        if (minutesDown == 0) minutesDown = 1; // Захист для швидких тестів у Postman

        // 2. Рахуємо недовироблений об'єм (Потужність_на_годину * (хвилини / 60))
        BigDecimal hoursDown = BigDecimal.valueOf(minutesDown).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal lostVolume = line.getCapacityPerHour().multiply(hoursDown).setScale(2, RoundingMode.HALF_UP);

        // 3. Зберігаємо звіт
        ProductionLossReport report = ProductionLossReport.builder()
                .event(event)
                .productionLine(line)
                .downtimeMinutes(minutesDown)
                .lostVolume(lostVolume)
                .build();
        lossReportRepository.save(report);

        log.info("📊 АНАЛІТИКА: Звіт створено! Лінія '{}' стояла {} хв. Втрачено {} од. продукції.",
                line.getName(), minutesDown, lostVolume);
    }
    // --- МОДУЛЬ ЕКСТРЕНОЇ ЛОГІСТИКИ ---
    private void rescuePerishableInventory() {
        log.info("🔎 Перевірка сировини на вразливих складах...");

        // 1. Шукаємо безпечний холодильник
        List<Warehouse> fridges = warehouseRepository.findByIsRefrigeratedTrue();
        if (fridges.isEmpty()) {
            log.error("❌ КРИТИЧНО: Немає доступних холодильників! Сировина під загрозою псування!");
            return;
        }
        Warehouse safeFridge = fridges.get(0); // Беремо перший вільний холодильник

        // 2. Шукаємо всю сировину
        List<InventoryItem> allItems = itemRepository.findAll();
        int rescuedCount = 0;

        for (InventoryItem item : allItems) {
            // Якщо товар швидко псується І зараз лежить НЕ в холодильнику
            if (item.getIsPerishable() && !item.getWarehouse().getIsRefrigerated()) {
                log.warn("🚚 ЕКСТРЕНА ЛОГІСТИКА: Переміщення '{}' ({} кг) зі складу '{}' до холодильника '{}'",
                        item.getProductName(), item.getQuantity(), item.getWarehouse().getName(), safeFridge.getName());

                // Переміщуємо
                item.setWarehouse(safeFridge);
                itemRepository.save(item);
                rescuedCount++;
            }
        }

        if (rescuedCount > 0) {
            log.info("✅ Успішно евакуйовано партій сировини: {}", rescuedCount);
        } else {
            log.info("✅ Вся сировина у безпеці, евакуація не потрібна.");
        }
    }
}