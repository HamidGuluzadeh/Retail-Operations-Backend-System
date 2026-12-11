package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.CashMovementType;

import java.math.BigDecimal;
import java.time.Instant;

public record CashMovementResponseDto(String id,
                                      String shiftId,
                                      String shiftNumber,
                                      String performedBy,
                                      String performedByName,
                                      String approvedBy,
                                      String approvedByName,
                                      CashMovementType movementType,
                                      BigDecimal amount,
                                      String reason,
                                      Instant createdAt,
                                      String createdBy) {

}
