package com.retail.ops.supply.dto.response;

import com.retail.ops.supply.model.GoodsReceiptStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record GoodsReceiptResponseDto(String id,
                                      String receiptNumber,
                                      String purchaseOrderId,
                                      String purchaseOrderNumber,
                                      String storeId,
                                      String storeName,
                                      String supplierId,
                                      String supplierName,
                                      String supplierInvoiceNumber,
                                      GoodsReceiptStatus status,
                                      LocalDate receivedDate,
                                      BigDecimal totalAmount,
                                      Instant completedAt,
                                      String completedBy,
                                      String notes,
                                      List<GoodsReceiptItemResponseDto> items,
                                      Instant createdAt,
                                      String createdBy,
                                      Instant updatedAt,
                                      String updatedBy) {

}
