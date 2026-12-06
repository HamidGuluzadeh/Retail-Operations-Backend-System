package com.retail.ops.inventory.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;

import java.math.BigDecimal;

public record StockTransferItemResponseDto(String id,
                                           String productId,
                                           String productSku,
                                           String productName,
                                           UnitOfMeasure unitOfMeasure,
                                           String batchId,
                                           String batchNumber,
                                           BigDecimal requestedQuantity,
                                           BigDecimal shippedQuantity,
                                           BigDecimal receivedQuantity,
                                           BigDecimal unitCost) {

}
