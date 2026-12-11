package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.ReturnReason;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SaleReturnResponseDto(String id,
                                    String returnNumber,
                                    String originalTransactionId,
                                    String originalReceiptNumber,
                                    String storeId,
                                    String storeName,
                                    String shiftId,
                                    String shiftNumber,
                                    String processedBy,
                                    String processedByName,
                                    String approvedBy,
                                    String approvedByName,
                                    PaymentMethod refundMethod,
                                    BigDecimal totalRefundAmount,
                                    ReturnReason reason,
                                    String notes,
                                    Instant returnedAt,
                                    List<SaleReturnItemResponseDto> items,
                                    Instant createdAt,
                                    String createdBy) {

}
