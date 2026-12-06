package com.retail.ops.inventory.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;

import java.math.BigDecimal;
import java.time.Instant;

public record StoreInventoryResponseDto(String id,
                                        String storeId,
                                        String storeCode,
                                        String storeName,
                                        String productId,
                                        String productSku,
                                        String productName,
                                        String categoryName,
                                        UnitOfMeasure unitOfMeasure,
                                        BigDecimal quantityOnHand,
                                        BigDecimal reservedQuantity,
                                        BigDecimal availableQuantity,
                                        BigDecimal minStockLevel,
                                        BigDecimal maxStockLevel,
                                        boolean lowStock,
                                        BigDecimal averageCost,
                                        Instant lastCountedAt,
                                        Instant createdAt,
                                        String createdBy,
                                        Instant updatedAt,
                                        String updatedBy) {

}
