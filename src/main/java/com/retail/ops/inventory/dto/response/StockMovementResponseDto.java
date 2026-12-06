package com.retail.ops.inventory.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;

import java.math.BigDecimal;
import java.time.Instant;

public record StockMovementResponseDto(String id,
                                       String storeId,
                                       String storeCode,
                                       String storeName,
                                       String productId,
                                       String productSku,
                                       String productName,
                                       UnitOfMeasure unitOfMeasure,
                                       String batchId,
                                       String batchNumber,
                                       StockMovementType movementType,
                                       BigDecimal quantity,
                                       BigDecimal balanceBefore,
                                       BigDecimal balanceAfter,
                                       BigDecimal unitCost,
                                       StockReferenceType referenceType,
                                       String referenceId,
                                       String reason,
                                       Instant createdAt,
                                       String createdBy) {

}
