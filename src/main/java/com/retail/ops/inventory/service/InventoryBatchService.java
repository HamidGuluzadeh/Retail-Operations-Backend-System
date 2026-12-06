package com.retail.ops.inventory.service;

import com.retail.ops.inventory.dto.request.UpdateBatchStatusRequestDto;
import com.retail.ops.inventory.dto.response.InventoryBatchResponseDto;
import com.retail.ops.inventory.model.BatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InventoryBatchService {

    Page<InventoryBatchResponseDto> getBatches(String storeId, String productId, BatchStatus status,
            String keyword, Pageable pageable);

    InventoryBatchResponseDto getBatchById(String batchId);

    InventoryBatchResponseDto updateBatchStatus(String batchId, UpdateBatchStatusRequestDto request);

    int refreshBatchExpiryStatuses(int expiringSoonDaysThreshold);

}
