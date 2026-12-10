package com.retail.ops.supply.dto.response;

import java.math.BigDecimal;

public record PurchaseOrderItemResponseDto(String id,
                                           String productId,
                                           String productSku,
                                           String productName,
                                           BigDecimal orderedQuantity,
                                           BigDecimal receivedQuantity,
                                           BigDecimal remainingQuantity,
                                           BigDecimal unitPrice,
                                           BigDecimal lineTotal) {

}
