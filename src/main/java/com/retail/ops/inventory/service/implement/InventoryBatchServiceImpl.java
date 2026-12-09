package com.retail.ops.inventory.service.implement;

import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.dto.request.UpdateBatchStatusRequestDto;
import com.retail.ops.inventory.dto.response.InventoryBatchResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.mapper.InventoryBatchMapper;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.inventory.repository.InventoryBatchRepository;
import com.retail.ops.inventory.service.InventoryBatchService;
import com.retail.ops.staff.repository.StoreRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class InventoryBatchServiceImpl implements InventoryBatchService {

    InventoryBatchRepository inventoryBatchRepository;
    StoreRepository storeRepository;
    InventoryBatchMapper inventoryBatchMapper;

    @Override
    public Page<InventoryBatchResponseDto> getBatches(String storeId, String productId, BatchStatus status,
                                                      String query, Pageable pageable) {
        ensureStoreExists(storeId);
        return inventoryBatchRepository.searchBatches(storeId, normalizeNullableId(productId), status,
                        normalizeSearchPattern(query), pageable).map(inventoryBatchMapper::mapEntityToResponse);
    }

    @Override
    public InventoryBatchResponseDto getBatchById(String batchId) {
        return inventoryBatchMapper.mapEntityToResponse(findBatchOrThrow(batchId));
    }

    @Override
    @Transactional
    public InventoryBatchResponseDto updateBatchStatus(String batchId, UpdateBatchStatusRequestDto request) {
        InventoryBatchEntity batch = findBatchOrThrow(batchId);
        validateStatusTransition(batch, request.status());

        batch.setStatus(request.status());
        return inventoryBatchMapper.mapEntityToResponse(inventoryBatchRepository.saveAndFlush(batch));
    }

    @Override
    @Transactional
    public int refreshBatchExpiryStatuses(int expiringSoonDaysThreshold) {
        validateThresholdDays(expiringSoonDaysThreshold);

        LocalDate today = LocalDate.now();
        List<InventoryBatchEntity> updatedBatches = new ArrayList<>();
        updatedBatches.addAll(collectExpiredBatchUpdates(today));
        updatedBatches.addAll(collectExpiringSoonBatchUpdates(today, expiringSoonDaysThreshold));

        if (!updatedBatches.isEmpty()) {
            inventoryBatchRepository.saveAllAndFlush(updatedBatches);
        }
        return updatedBatches.size();
    }

    private void validateStatusTransition(InventoryBatchEntity batch, BatchStatus targetStatus) {
        if (batch.getStatus() == BatchStatus.DEPLETED) {
            throw new ConflictException("Tükənmiş (DEPLETED) partiyanın statusu dəyişdirilə bilməz");
        }

        if (targetStatus == BatchStatus.DEPLETED && batch.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Qalığı 0-dan böyük olan partiya DEPLETED edilə bilməz");
        }

        boolean isActivating = targetStatus == BatchStatus.ACTIVE || targetStatus == BatchStatus.EXPIRING_SOON;

        if (isActivating && batch.getExpiryDate() != null && !batch.getExpiryDate().isAfter(LocalDate.now())) {
            throw new ConflictException("Son istifadə tarixi bitmiş partiya aktivləşdirilə bilməz");
        }
    }

    private List<InventoryBatchEntity> collectExpiredBatchUpdates(LocalDate today) {
        List<InventoryBatchEntity> expiredBatches = inventoryBatchRepository.findAllByStatusInAndExpiryDateBefore(
                List.of(BatchStatus.ACTIVE, BatchStatus.EXPIRING_SOON),
                today.plusDays(1)
        );

        for (InventoryBatchEntity batch : expiredBatches) {
            batch.setStatus(BatchStatus.EXPIRED);
        }

        return expiredBatches;
    }

    private List<InventoryBatchEntity> collectExpiringSoonBatchUpdates(LocalDate today, int daysThreshold) {
        List<InventoryBatchEntity> expiringSoonBatches = inventoryBatchRepository.findAllByStatusAndExpiryDateBetween(
                BatchStatus.ACTIVE,
                today.plusDays(1),
                today.plusDays(daysThreshold)
        );

        for (InventoryBatchEntity batch : expiringSoonBatches) {
            batch.setStatus(BatchStatus.EXPIRING_SOON);
        }

        return expiringSoonBatches;
    }

    private void validateThresholdDays(int daysThreshold) {
        if (daysThreshold < 1) {
            throw new BadRequestException("Xəbərdarlıq gün həddi ən azı 1 olmalıdır");
        }
    }

    private InventoryBatchEntity findBatchOrThrow(String batchId) {
        return inventoryBatchRepository.findWithDetailsById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Partiya tapılmadı: " + batchId));
    }

    private void ensureStoreExists(String storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı: " + storeId);
        }
    }

    private String normalizeSearchPattern(String query) {
        return (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
    }

    private String normalizeNullableId(String id) {
        return (id != null && !id.isBlank()) ? id : null;
    }
}