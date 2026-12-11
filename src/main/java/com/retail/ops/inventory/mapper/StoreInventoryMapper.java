package com.retail.ops.inventory.mapper;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.dto.request.AdjustStockRequestDto;
import com.retail.ops.inventory.dto.request.DeductStockRequestDto;
import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.dto.request.UpdateStockThresholdsRequestDto;
import com.retail.ops.inventory.dto.response.StoreInventoryResponseDto;
import com.retail.ops.inventory.entity.StoreInventoryEntity;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.staff.entity.StoreEntity;
import org.mapstruct.*;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface StoreInventoryMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeCode", source = "store.code")
    @Mapping(target = "storeName", source = "store.name")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "categoryName", source = "product.category.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    @Mapping(target = "availableQuantity", expression = "java(calculateAvailableQuantity(entity))")
    @Mapping(target = "lowStock", expression = "java(isLowStock(entity))")
    StoreInventoryResponseDto mapEntityToResponse(StoreInventoryEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "quantityOnHand", ignore = true)
    @Mapping(target = "reservedQuantity", ignore = true)
    @Mapping(target = "averageCost", ignore = true)
    @Mapping(target = "lastCountedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void mapUpdateThresholdsRequestToEntity(UpdateStockThresholdsRequestDto request, @MappingTarget StoreInventoryEntity entity);

    default StoreInventoryEntity toInitialInventory(StoreEntity store, ProductEntity product, BigDecimal initialCost) {
        return StoreInventoryEntity.builder()
                .store(store)
                .product(product)
                .quantityOnHand(BigDecimal.ZERO)
                .reservedQuantity(BigDecimal.ZERO)
                .minStockLevel(BigDecimal.ZERO)
                .averageCost(initialCost)
                .build();
    }

    default ReceiveStockRequestDto toInboundReceiveRequest(AdjustStockRequestDto request, BigDecimal unitCost) {
        return new ReceiveStockRequestDto(
                request.storeId(), request.productId(), request.quantity(), unitCost,
                request.batchNumber(), request.manufactureDate(), request.expiryDate(),
                StockMovementType.ADJUSTMENT_IN, StockReferenceType.MANUAL_ADJUSTMENT, null, request.reason()
        );
    }

    default DeductStockRequestDto toOutboundDeductRequest(
            AdjustStockRequestDto request,
            String explicitBatchId,
            StockReferenceType referenceType
    ) {
        return new DeductStockRequestDto(
                request.storeId(), request.productId(), request.quantity(), explicitBatchId, false,
                request.movementType(), referenceType, null, request.reason()
        );
    }

    default BigDecimal calculateAvailableQuantity(StoreInventoryEntity entity) {
        BigDecimal onHand = entity.getQuantityOnHand() != null ? entity.getQuantityOnHand() : BigDecimal.ZERO;
        BigDecimal reserved = entity.getReservedQuantity() != null ? entity.getReservedQuantity() : BigDecimal.ZERO;
        return onHand.subtract(reserved);
    }

    default boolean isLowStock(StoreInventoryEntity entity) {
        BigDecimal minLevel = entity.getMinStockLevel() != null ? entity.getMinStockLevel() : BigDecimal.ZERO;
        return calculateAvailableQuantity(entity).compareTo(minLevel) <= 0;
    }
}