package com.retail.ops.inventory.mapper;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.dto.response.InventoryBatchResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.staff.entity.StoreEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.time.LocalDate;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface InventoryBatchMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeCode", source = "store.code")
    @Mapping(target = "storeName", source = "store.name")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    InventoryBatchResponseDto mapEntityToResponse(InventoryBatchEntity entity);

    default InventoryBatchEntity toNewBatch(
            StoreEntity store,
            ProductEntity product,
            String normalizedBatchNumber,
            ReceiveStockRequestDto request,
            LocalDate expiryDate,
            BatchStatus status
    ) {
        return InventoryBatchEntity.builder()
                .store(store)
                .product(product)
                .batchNumber(normalizedBatchNumber)
                .manufactureDate(request.manufactureDate())
                .expiryDate(expiryDate)
                .initialQuantity(request.quantity())
                .remainingQuantity(request.quantity())
                .unitCost(request.unitCost())
                .status(status)
                .build();
    }
}