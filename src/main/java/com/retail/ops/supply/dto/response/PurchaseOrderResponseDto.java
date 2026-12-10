package com.retail.ops.supply.dto.response;

import com.retail.ops.supply.model.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderResponseDto(String id,
                                       String orderNumber,
                                       String supplierId,
                                       String supplierName,
                                       String storeId,
                                       String storeName,
                                       PurchaseOrderStatus status,
                                       LocalDate expectedDeliveryDate,
                                       BigDecimal totalAmount,
                                       Instant approvedAt,
                                       String approvedBy,
                                       Instant orderedAt,
                                       String orderedBy,
                                       String notes,
                                       List<PurchaseOrderItemResponseDto> items,
                                       Instant createdAt,
                                       String createdBy,
                                       Instant updatedAt,
                                       String updatedBy) {

}
