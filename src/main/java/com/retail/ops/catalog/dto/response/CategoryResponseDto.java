package com.retail.ops.catalog.dto.response;

import com.retail.ops.catalog.model.CategoryStatus;

import java.time.Instant;

public record CategoryResponseDto(String id,
                                  String code,
                                  String name,
                                  String parentId,
                                  String parentCode,
                                  String parentName,
                                  CategoryStatus status,
                                  Instant createdAt,
                                  String createdBy,
                                  Instant updatedAt,
                                  String updatedBy) {

}
