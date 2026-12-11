package com.retail.ops.pos.dto.response;

import java.math.BigDecimal;

public record SaleItemResponseDto(String id,
                                  String productId,
                                  String productSku,
                                  String productName,
                                  String storeProductId,
                                  String scannedBarcode,
                                  BigDecimal quantity,
                                  BigDecimal returnedQuantity,
                                  BigDecimal unitPrice,
                                  BigDecimal discountAmount,
                                  BigDecimal taxRate,
                                  BigDecimal lineTotal) {

}
