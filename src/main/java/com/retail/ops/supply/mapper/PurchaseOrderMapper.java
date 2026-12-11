package com.retail.ops.supply.mapper;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.supply.dto.request.PurchaseOrderItemRequestDto;
import com.retail.ops.supply.dto.request.UpdatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.response.PurchaseOrderItemResponseDto;
import com.retail.ops.supply.dto.response.PurchaseOrderResponseDto;
import com.retail.ops.supply.entity.PurchaseOrderEntity;
import com.retail.ops.supply.entity.PurchaseOrderItemEntity;
import com.retail.ops.supply.entity.SupplierEntity;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface PurchaseOrderMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "remainingQuantity", expression = "java(entity.getOrderedQuantity().subtract(entity.getReceivedQuantity()))")
    PurchaseOrderItemResponseDto mapItemEntityToResponse(PurchaseOrderItemEntity entity);

    List<PurchaseOrderItemResponseDto> mapItemEntitiesToResponse(List<PurchaseOrderItemEntity> entities);

    @Mapping(target = "supplierId", source = "order.supplier.id")
    @Mapping(target = "supplierName", source = "order.supplier.name")
    @Mapping(target = "storeId", source = "order.store.id")
    @Mapping(target = "storeName", source = "order.store.name")
    @Mapping(target = "items", source = "items")
    PurchaseOrderResponseDto mapEntityToResponse(PurchaseOrderEntity order, List<PurchaseOrderItemEntity> items);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderNumber", source = "orderNumber")
    @Mapping(target = "supplier", source = "supplier")
    @Mapping(target = "store", source = "store")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "expectedDeliveryDate", source = "expectedDeliveryDate")
    @Mapping(target = "totalAmount", source = "totalAmount")
    @Mapping(target = "notes", source = "notes")
    @Mapping(target = "approvedAt", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "orderedAt", ignore = true)
    @Mapping(target = "orderedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    PurchaseOrderEntity toNewPurchaseOrder(SupplierEntity supplier, StoreEntity store, String orderNumber,
            LocalDate expectedDeliveryDate, PurchaseOrderStatus status, BigDecimal totalAmount, String notes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "purchaseOrder", source = "order")
    @Mapping(target = "product", source = "product")
    @Mapping(target = "orderedQuantity", source = "request.orderedQuantity")
    @Mapping(target = "receivedQuantity", source = "receivedQuantity")
    @Mapping(target = "unitPrice", source = "request.unitPrice")
    @Mapping(target = "lineTotal", source = "lineTotal")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    PurchaseOrderItemEntity toNewPurchaseOrderItem(PurchaseOrderEntity order, ProductEntity product,
            PurchaseOrderItemRequestDto request, BigDecimal receivedQuantity, BigDecimal lineTotal);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderNumber", ignore = true)
    @Mapping(target = "supplier", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "approvedAt", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "orderedAt", ignore = true)
    @Mapping(target = "orderedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateEntityFromRequest(UpdatePurchaseOrderRequestDto request, @MappingTarget PurchaseOrderEntity entity);

}