package com.retail.ops.inventory.dto.response;

import com.retail.ops.inventory.model.TransferStatus;

import java.time.Instant;
import java.util.List;

public record StockTransferResponseDto(String id,
                                       String transferNumber,
                                       String sourceStoreId,
                                       String sourceStoreCode,
                                       String sourceStoreName,
                                       String targetStoreId,
                                       String targetStoreCode,
                                       String targetStoreName,
                                       TransferStatus status,
                                       String notes,
                                       Instant approvedAt,
                                       String approvedBy,
                                       Instant shippedAt,
                                       String shippedBy,
                                       Instant receivedAt,
                                       String receivedBy,
                                       List<StockTransferItemResponseDto> items,
                                       Instant createdAt,
                                       String createdBy,
                                       Instant updatedAt,
                                       String updatedBy) {

}
