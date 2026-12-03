package com.retail.ops.catalog.dto.response;

import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.UnitOfMeasure;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponseDto(String id,
                                 String sku,
                                 String name,
                                 String description,
                                 String categoryId,
                                 String categoryCode,
                                 String categoryName,
                                 String brand,
                                 UnitOfMeasure unitOfMeasure,
                                 StorageCondition storageCondition,
                                 Integer shelfLifeDays,
                                 BigDecimal vatRate,
                                 BigDecimal costPrice,
                                 BigDecimal baseSellingPrice,
                                 ProductStatus status,
                                 List<ProductBarcodeResponseDto> barcodes,
                                 Instant createdAt,
                                 String createdBy,
                                 Instant updatedAt,
                                 String updatedBy) {

}
