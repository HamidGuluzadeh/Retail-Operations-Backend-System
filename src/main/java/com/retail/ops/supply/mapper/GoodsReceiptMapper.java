package com.retail.ops.supply.mapper;

import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.supply.dto.request.GoodsReceiptItemRequestDto;
import com.retail.ops.supply.dto.request.UpdateGoodsReceiptRequestDto;
import com.retail.ops.supply.dto.response.GoodsReceiptItemResponseDto;
import com.retail.ops.supply.dto.response.GoodsReceiptResponseDto;
import com.retail.ops.supply.entity.GoodsReceiptEntity;
import com.retail.ops.supply.entity.GoodsReceiptItemEntity;
import com.retail.ops.supply.entity.PurchaseOrderEntity;
import com.retail.ops.supply.entity.PurchaseOrderItemEntity;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface GoodsReceiptMapper {

    @Mapping(target = "purchaseOrderItemId", source = "purchaseOrderItem.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    GoodsReceiptItemResponseDto mapItemEntityToResponse(GoodsReceiptItemEntity entity);

    List<GoodsReceiptItemResponseDto> mapItemEntitiesToResponse(List<GoodsReceiptItemEntity> entities);

    @Mapping(target = "purchaseOrderId", source = "receipt.purchaseOrder.id")
    @Mapping(target = "purchaseOrderNumber", source = "receipt.purchaseOrder.orderNumber")
    @Mapping(target = "storeId", source = "receipt.store.id")
    @Mapping(target = "storeName", source = "receipt.store.name")
    @Mapping(target = "supplierId", source = "receipt.supplier.id")
    @Mapping(target = "supplierName", source = "receipt.supplier.name")
    @Mapping(target = "items", source = "items")
    GoodsReceiptResponseDto mapEntityToResponse(GoodsReceiptEntity receipt, List<GoodsReceiptItemEntity> items);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "receiptNumber", source = "receiptNumber")
    @Mapping(target = "purchaseOrder", source = "order")
    @Mapping(target = "store", source = "order.store")
    @Mapping(target = "supplier", source = "order.supplier")
    @Mapping(target = "supplierInvoiceNumber", source = "supplierInvoiceNumber")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "receivedDate", source = "receivedDate")
    @Mapping(target = "totalAmount", source = "totalAmount")
    @Mapping(target = "notes", source = "notes")
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "completedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    GoodsReceiptEntity toNewGoodsReceipt(
            PurchaseOrderEntity order,
            String receiptNumber,
            String supplierInvoiceNumber,
            LocalDate receivedDate,
            GoodsReceiptStatus status,
            BigDecimal totalAmount,
            String notes
    );

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "goodsReceipt", source = "receipt")
    @Mapping(target = "purchaseOrderItem", source = "poItem")
    @Mapping(target = "product", source = "poItem.product")
    @Mapping(target = "batchNumber", source = "batchNumber")
    @Mapping(target = "manufactureDate", source = "request.manufactureDate")
    @Mapping(target = "expiryDate", source = "effectiveExpiryDate")
    @Mapping(target = "receivedQuantity", source = "request.receivedQuantity")
    @Mapping(target = "unitCost", source = "request.unitCost")
    @Mapping(target = "lineTotal", source = "lineTotal")
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    GoodsReceiptItemEntity toNewGoodsReceiptItem(
            GoodsReceiptEntity receipt,
            PurchaseOrderItemEntity poItem,
            GoodsReceiptItemRequestDto request,
            String batchNumber,
            LocalDate effectiveExpiryDate,
            BigDecimal lineTotal
    );

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "receiptNumber", ignore = true)
    @Mapping(target = "purchaseOrder", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "supplier", ignore = true)
    @Mapping(target = "supplierInvoiceNumber", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalAmount", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "completedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateEntityFromRequest(UpdateGoodsReceiptRequestDto request, @MappingTarget GoodsReceiptEntity entity);

    @Mapping(target = "storeId", source = "receipt.store.id")
    @Mapping(target = "productId", source = "item.product.id")
    @Mapping(target = "quantity", source = "item.receivedQuantity")
    @Mapping(target = "unitCost", source = "item.unitCost")
    @Mapping(target = "batchNumber", source = "item.batchNumber")
    @Mapping(target = "manufactureDate", source = "item.manufactureDate")
    @Mapping(target = "expiryDate", source = "item.expiryDate")
    @Mapping(target = "movementType", source = "movementType")
    @Mapping(target = "referenceType", source = "referenceType")
    @Mapping(target = "referenceId", source = "receipt.id")
    @Mapping(target = "reason", source = "reason")
    ReceiveStockRequestDto toReceiveStockRequest(
            GoodsReceiptEntity receipt,
            GoodsReceiptItemEntity item,
            StockMovementType movementType,
            StockReferenceType referenceType,
            String reason
    );

}