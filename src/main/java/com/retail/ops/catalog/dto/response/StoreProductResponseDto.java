package com.retail.ops.catalog.dto.response;

import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.model.UnitOfMeasure;

import java.math.BigDecimal;
import java.time.Instant;

public record StoreProductResponseDto(String id,
                                      String storeId,
                                      String storeCode,
                                      String storeName,
                                      String productId,
                                      String productSku,
                                      String productName,
                                      String categoryName,
                                      UnitOfMeasure unitOfMeasure,
                                      BigDecimal vatRate,
                                      BigDecimal baseSellingPrice,
                                      BigDecimal sellingPrice,
                                      StoreProductStatus status,
                                      Instant createdAt,
                                      String createdBy,
                                      Instant updatedAt,
                                      String updatedBy) {

}
