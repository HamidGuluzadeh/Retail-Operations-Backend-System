package com.retail.ops.inventory.scheduler;

import com.retail.ops.inventory.service.InventoryBatchService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BatchExpiryScheduler {
    InventoryBatchService inventoryBatchService;

    @NonFinal
    @Value("${app.inventory.scheduler.expiry.threshold-days}")
    int expiringSoonDaysThreshold;

    @Scheduled(cron = "${app.inventory.scheduler.expiry.cron}")
    public void refreshBatchExpiryStatuses() {
        log.info("Partiyaların son istifadə tarixi yoxlanışı başladı (hədd: {} gün)", expiringSoonDaysThreshold);
        try {
            int updatedCount = inventoryBatchService.refreshBatchExpiryStatuses(expiringSoonDaysThreshold);
            log.info("Partiyaların status yenilənməsi tamamlandı. Yenilənən partiya sayı: {}", updatedCount);
        } catch (Exception ex) {
            log.error("Partiyaların son istifadə tarixi yenilənərkən xəta baş verdi", ex);
        }
    }
}