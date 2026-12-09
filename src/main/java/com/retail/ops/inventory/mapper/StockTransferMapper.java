package com.retail.ops.inventory.mapper;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.dto.request.*;
import com.retail.ops.inventory.dto.response.StockTransferItemResponseDto;
import com.retail.ops.inventory.dto.response.StockTransferResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.entity.StockTransferEntity;
import com.retail.ops.inventory.entity.StockTransferItemEntity;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import org.mapstruct.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface StockTransferMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    @Mapping(target = "batchId", source = "batch.id")
    @Mapping(target = "batchNumber", source = "batch.batchNumber")
    StockTransferItemResponseDto mapItemEntityToResponse(StockTransferItemEntity entity);

    List<StockTransferItemResponseDto> mapItemEntitiesToResponses(List<StockTransferItemEntity> entities);

    @Mapping(target = "sourceStoreId", source = "transfer.sourceStore.id")
    @Mapping(target = "sourceStoreCode", source = "transfer.sourceStore.code")
    @Mapping(target = "sourceStoreName", source = "transfer.sourceStore.name")
    @Mapping(target = "targetStoreId", source = "transfer.targetStore.id")
    @Mapping(target = "targetStoreCode", source = "transfer.targetStore.code")
    @Mapping(target = "targetStoreName", source = "transfer.targetStore.name")
    @Mapping(target = "items", source = "items")
    StockTransferResponseDto mapEntityToResponse(StockTransferEntity transfer, List<StockTransferItemEntity> items);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transferNumber", ignore = true)
    @Mapping(target = "sourceStore", ignore = true)
    @Mapping(target = "targetStore", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "approvedAt", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "shippedAt", ignore = true)
    @Mapping(target = "shippedBy", ignore = true)
    @Mapping(target = "receivedAt", ignore = true)
    @Mapping(target = "receivedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    StockTransferEntity mapCreateRequestToEntity(CreateStockTransferRequestDto request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transferNumber", ignore = true)
    @Mapping(target = "sourceStore", ignore = true)
    @Mapping(target = "targetStore", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "approvedAt", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "shippedAt", ignore = true)
    @Mapping(target = "shippedBy", ignore = true)
    @Mapping(target = "receivedAt", ignore = true)
    @Mapping(target = "receivedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void mapUpdateRequestToEntity(UpdateStockTransferRequestDto request, @MappingTarget StockTransferEntity entity);

    default StockTransferItemEntity toNewItem(
            StockTransferEntity transfer,
            ProductEntity product,
            InventoryBatchEntity batch,
            BigDecimal requestedQuantity,
            BigDecimal unitCost
    ) {
        return StockTransferItemEntity.builder()
                .transfer(transfer)
                .product(product)
                .batch(batch)
                .requestedQuantity(requestedQuantity)
                .shippedQuantity(BigDecimal.ZERO)
                .receivedQuantity(BigDecimal.ZERO)
                .unitCost(unitCost)
                .build();
    }

    default DeductStockRequestDto toTransferOutRequest(
            StockTransferEntity transfer,
            StockTransferItemEntity item,
            BigDecimal shippedQty
    ) {
        return new DeductStockRequestDto(
                transfer.getSourceStore().getId(), item.getProduct().getId(), shippedQty,
                item.getBatch() != null ? item.getBatch().getId() : null, false,
                StockMovementType.TRANSFER_OUT, StockReferenceType.STOCK_TRANSFER,
                transfer.getId(), "Transfer göndərişi: " + transfer.getTransferNumber()
        );
    }

    default ReceiveStockRequestDto toTransferInRequest(
            StockTransferEntity transfer,
            StockTransferItemEntity item,
            ReceiveTransferItemRequestDto reqItem
    ) {
        InventoryBatchEntity sourceBatch = item.getBatch();
        String batchNumber = (reqItem.batchNumber() != null && !reqItem.batchNumber().isBlank())
                ? reqItem.batchNumber()
                : (sourceBatch != null ? sourceBatch.getBatchNumber() : null);
        LocalDate manufactureDate = reqItem.manufactureDate() != null
                ? reqItem.manufactureDate()
                : (sourceBatch != null ? sourceBatch.getManufactureDate() : null);
        LocalDate expiryDate = reqItem.expiryDate() != null
                ? reqItem.expiryDate()
                : (sourceBatch != null ? sourceBatch.getExpiryDate() : null);

        return new ReceiveStockRequestDto(
                transfer.getTargetStore().getId(), item.getProduct().getId(), reqItem.receivedQuantity(),
                item.getUnitCost(), batchNumber, manufactureDate, expiryDate,
                StockMovementType.TRANSFER_IN, StockReferenceType.STOCK_TRANSFER,
                transfer.getId(), "Transfer qəbulu: " + transfer.getTransferNumber()
        );
    }
}