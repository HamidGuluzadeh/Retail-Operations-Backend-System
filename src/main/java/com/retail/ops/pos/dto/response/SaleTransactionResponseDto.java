package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.SaleStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SaleTransactionResponseDto(String id,
                                         String receiptNumber,
                                         String storeId,
                                         String storeName,
                                         String shiftId,
                                         String shiftNumber,
                                         String cashierId,
                                         String cashierName,
                                         SaleStatus status,
                                         BigDecimal subtotalAmount,
                                         BigDecimal discountAmount,
                                         BigDecimal taxAmount,
                                         BigDecimal grandTotal,
                                         String fiscalReceiptId,
                                         String voidReason,
                                         String voidedBy,
                                         String voidedByName,
                                         Instant transactedAt,
                                         List<SaleItemResponseDto> items,
                                         List<SalePaymentResponseDto> payments,
                                         Instant createdAt,
                                         String createdBy) {

}
