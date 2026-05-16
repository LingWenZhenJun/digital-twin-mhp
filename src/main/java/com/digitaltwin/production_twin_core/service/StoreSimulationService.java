package com.digitaltwin.production_twin_core.service;

import com.digitaltwin.production_twin_core.entity.*;
import com.digitaltwin.production_twin_core.repository.ProductionLineRepository;
import com.digitaltwin.production_twin_core.repository.ProductionPlanRepository;
import com.digitaltwin.production_twin_core.repository.StoreItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class StoreSimulationService {

    private final StoreItemRepository storeRepository;
    // [НОВЕ] Додаємо доступ до ліній та планів
    private final ProductionLineRepository lineRepository;
    private final ProductionPlanRepository planRepository;

    private final Random random = new Random();

    @Scheduled(fixedRate = 10000)
    public void simulateCustomerPurchases() {
        List<StoreItem> items = storeRepository.findAll();
        if (items.isEmpty()) return;

        for (StoreItem item : items) {
            if (item.getCurrentQuantity() > 0) {
                int boughtAmount = random.nextInt(5) + 1;
                int newQuantity = Math.max(0, item.getCurrentQuantity() - boughtAmount);
                item.setCurrentQuantity(newQuantity);
                storeRepository.save(item);

                // Якщо товару стало менше мінімуму — система діє автоматично!
                if (newQuantity < item.getMinRequired()) {
                    log.warn("📉 МАГАЗИН: Дефіцит '{}' ({} кг). Ініціалізація алгоритму поповнення...",
                            item.getProductName(), newQuantity);

                    triggerAutomaticProduction(item.getProductName());
                }
            }
        }
    }

    // --- МОДУЛЬ ПРИЙНЯТТЯ РІШЕНЬ ---
    private void triggerAutomaticProduction(String productName) {
        // 1. Перевіряємо, чи вже немає активного плану на цей товар, щоб не наплодити зайвого
        boolean alreadyProducing = planRepository.findAll().stream()
                .anyMatch(plan -> plan.getProductName().equals(productName) && plan.getStatus() == PlanStatus.IN_PROGRESS);

        if (alreadyProducing) {
            return; // План вже виконується, просто чекаємо
        }

        // 2. Шукаємо вільну лінію (ту, що на паузі)
        List<ProductionLine> pausedLines = lineRepository.findByCurrentStatus(LineStatus.PAUSED);

        if (!pausedLines.isEmpty()) {
            ProductionLine line = pausedLines.get(0); // Беремо першу вільну

            // 3. Вмикаємо лінію
            line.setCurrentStatus(LineStatus.ACTIVE);
            lineRepository.save(line);

            // 4. Оцінюємо та створюємо оптимальний план (наприклад, ціль 500 кг)
            ProductionPlan autoPlan = ProductionPlan.builder()
                    .productionLine(line)
                    .productName(productName)
                    .targetVolume(BigDecimal.valueOf(500.00))
                    .status(PlanStatus.IN_PROGRESS)
                    .plannedStart(LocalDateTime.now())
                    .plannedEnd(LocalDateTime.now().plusHours(2)) // План на 2 години
                    .build();

            planRepository.save(autoPlan);

            log.info("🤖 АВТОМАТИЗАЦІЯ: Системою самостійно увімкнено '{}' та створено план на виготовлення {}.",
                    line.getName(), productName);
        } else {
            log.warn("⚠️ АВТОМАТИЗАЦІЯ: Всі лінії зайняті або офлайн! Неможливо автоматично запустити виробництво.");
        }
    }
}