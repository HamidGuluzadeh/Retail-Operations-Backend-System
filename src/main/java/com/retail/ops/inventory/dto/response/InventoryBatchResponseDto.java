package com.retail.ops.inventory.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.inventory.model.BatchStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InventoryBatchResponseDto(String id,
                                        String storeId,
                                        String storeCode,
                                        String storeName,
                                        String productId,
                                        String productSku,
                                        String productName,
                                        UnitOfMeasure unitOfMeasure,
                                        String batchNumber,
                                        LocalDate manufactureDate,
                                        LocalDate expiryDate,
                                        BigDecimal initialQuantity,
                                        BigDecimal remainingQuantity,
                                        BigDecimal unitCost,
                                        BatchStatus status,
                                        Instant createdAt,
                                        String createdBy,
                                        Instant updatedAt,
                                        String updatedBy) {

}
