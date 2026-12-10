package com.retail.ops.supply.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoodsReceiptItemResponseDto(String id,
                                          String purchaseOrderItemId,
                                          String productId,
                                          String productSku,
                                          String productName,
                                          String batchNumber,
                                          LocalDate manufactureDate,
                                          LocalDate expiryDate,
                                          BigDecimal receivedQuantity,
                                          BigDecimal unitCost,
                                          BigDecimal lineTotal) {

}
