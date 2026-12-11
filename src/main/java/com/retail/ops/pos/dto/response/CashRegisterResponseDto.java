package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.RegisterStatus;

import java.time.Instant;

public record CashRegisterResponseDto(String id,
                                      String storeId,
                                      String storeName,
                                      String registerCode,
                                      String name,
                                      String fiscalSerialNumber,
                                      RegisterStatus status,
                                      Instant createdAt,
                                      String createdBy,
                                      Instant updatedAt,
                                      String updatedBy) {

}
