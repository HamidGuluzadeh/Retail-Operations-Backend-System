package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.ShiftStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CashierShiftResponseDto(String id,
                                      String shiftNumber,
                                      String storeId,
                                      String storeName,
                                      String registerId,
                                      String registerCode,
                                      String cashierId,
                                      String cashierName,
                                      String closedBy,
                                      String closedByName,
                                      ShiftStatus status,
                                      Instant openedAt,
                                      Instant closedAt,
                                      BigDecimal openingFloat,
                                      BigDecimal expectedCash,
                                      BigDecimal countedCash,
                                      BigDecimal cashVariance,
                                      BigDecimal totalCashSales,
                                      BigDecimal totalCardSales,
                                      BigDecimal totalOtherSales,
                                      BigDecimal totalRefunds,
                                      String notes,
                                      Instant createdAt,
                                      String createdBy,
                                      Instant updatedAt,
                                      String updatedBy) {

}
