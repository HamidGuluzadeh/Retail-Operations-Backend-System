package com.retail.ops.inventory.mapper;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.dto.request.DeductStockRequestDto;
import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.dto.request.RestoreStockRequestDto;
import com.retail.ops.inventory.dto.request.ReturnWriteOffRequestDto;
import com.retail.ops.inventory.dto.response.StockMovementResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.entity.StockMovementEntity;
import com.retail.ops.inventory.entity.StoreInventoryEntity;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.staff.entity.StoreEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface StockMovementMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeCode", source = "store.code")
    @Mapping(target = "storeName", source = "store.name")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    @Mapping(target = "batchId", source = "batch.id")
    @Mapping(target = "batchNumber", source = "batch.batchNumber")
    StockMovementResponseDto mapEntityToResponse(StockMovementEntity entity);

    default StockMovementEntity toInboundMovement(
            StoreEntity store,
            ProductEntity product,
            InventoryBatchEntity batch,
            ReceiveStockRequestDto request,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        return StockMovementEntity.builder()
                .store(store)
                .product(product)
                .batch(batch)
                .movementType(request.movementType())
                .quantity(request.quantity())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .unitCost(request.unitCost())
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();
    }

    default StockMovementEntity toOutboundMovement(
            StoreInventoryEntity inventory,
            InventoryBatchEntity batch,
            DeductStockRequestDto request,
            BigDecimal deductedQuantity,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        return StockMovementEntity.builder()
                .store(inventory.getStore())
                .product(inventory.getProduct())
                .batch(batch)
                .movementType(request.movementType())
                .quantity(deductedQuantity.negate())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .unitCost(batch != null ? batch.getUnitCost() : inventory.getAverageCost())
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();
    }

    default StockMovementEntity toRestoreMovement(
            StoreInventoryEntity inventory,
            InventoryBatchEntity batch,
            RestoreStockRequestDto request,
            BigDecimal restoredQuantity,
            BigDecimal unitCost,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        return StockMovementEntity.builder()
                .store(inventory.getStore())
                .product(inventory.getProduct())
                .batch(batch)
                .movementType(request.movementType())
                .quantity(restoredQuantity)
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .unitCost(unitCost)
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();
    }

    default StockMovementEntity toReturnInMovement(
            StoreInventoryEntity inventory,
            ReturnWriteOffRequestDto request,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        return StockMovementEntity.builder()
                .store(inventory.getStore())
                .product(inventory.getProduct())
                .movementType(StockMovementType.POS_RETURN)
                .quantity(request.quantity())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .unitCost(request.unitCost())
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();
    }

    default StockMovementEntity toReturnWriteOffMovement(
            StoreInventoryEntity inventory,
            ReturnWriteOffRequestDto request,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
        return StockMovementEntity.builder()
                .store(inventory.getStore())
                .product(inventory.getProduct())
                .movementType(request.writeOffType())
                .quantity(request.quantity().negate())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .unitCost(request.unitCost())
                .referenceType(request.referenceType())
                .referenceId(request.referenceId())
                .reason(request.reason())
                .build();
    }
}