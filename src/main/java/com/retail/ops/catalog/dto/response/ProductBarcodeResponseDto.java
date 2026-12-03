package com.retail.ops.catalog.dto.response;

import com.retail.ops.catalog.model.BarcodeType;

import java.time.Instant;

public record ProductBarcodeResponseDto(String id,
                                        String barcode,
                                        BarcodeType barcodeType,
                                        Boolean isPrimary,
                                        Instant createdAt,
                                        String createdBy) {

}
