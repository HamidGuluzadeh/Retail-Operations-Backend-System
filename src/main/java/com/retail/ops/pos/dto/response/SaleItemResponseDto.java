package com.retail.ops.pos.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;

import java.math.BigDecimal;

public record SaleItemResponseDto(String id,
                                  String productId,
                                  String productSku,
                                  String productName,
                                  UnitOfMeasure unitOfMeasure,
                                  String storeProductId,
                                  String scannedBarcode,
                                  BigDecimal quantity,
                                  BigDecimal returnedQuantity,
                                  BigDecimal unitPrice,
                                  BigDecimal discountAmount,
                                  BigDecimal taxRate,
                                  BigDecimal lineTotal) {

}
