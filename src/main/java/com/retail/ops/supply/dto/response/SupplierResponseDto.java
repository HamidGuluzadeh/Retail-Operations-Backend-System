package com.retail.ops.supply.dto.response;

import com.retail.ops.supply.model.SupplierStatus;

import java.time.Instant;

public record SupplierResponseDto(String id,
                                  String code,
                                  String name,
                                  String taxId,
                                  String contactPerson,
                                  String phone,
                                  String email,
                                  String address,
                                  Integer paymentTermsDays,
                                  Integer leadTimeDays,
                                  SupplierStatus status,
                                  String notes,
                                  Instant createdAt,
                                  String createdBy,
                                  Instant updatedAt,
                                  String updatedBy) {

}
