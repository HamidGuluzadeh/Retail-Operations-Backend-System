package com.retail.ops.pos.mapper;

import com.retail.ops.catalog.entity.StoreProductEntity;
import com.retail.ops.inventory.dto.request.DeductStockRequestDto;
import com.retail.ops.inventory.dto.request.RestoreStockRequestDto;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.pos.dto.request.CreateSaleRequestDto;
import com.retail.ops.pos.dto.request.SalePaymentRequestDto;
import com.retail.ops.pos.dto.response.SaleItemResponseDto;
import com.retail.ops.pos.dto.response.SalePaymentResponseDto;
import com.retail.ops.pos.dto.response.SaleTransactionResponseDto;
import com.retail.ops.pos.entity.SaleItemEntity;
import com.retail.ops.pos.entity.SalePaymentEntity;
import com.retail.ops.pos.entity.SaleTransactionEntity;
import com.retail.ops.staff.entity.EmployeeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SaleTransactionMapper {

    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    @Mapping(target = "storeProductId", source = "storeProduct.id")
    SaleItemResponseDto mapItemEntityToResponse(SaleItemEntity entity);

    List<SaleItemResponseDto> mapItemEntitiesToResponses(List<SaleItemEntity> entities);

    SalePaymentResponseDto mapPaymentEntityToResponse(SalePaymentEntity entity);

    List<SalePaymentResponseDto> mapPaymentEntitiesToResponses(List<SalePaymentEntity> entities);

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "receiptNumber", source = "entity.receiptNumber")
    @Mapping(target = "storeId", source = "entity.store.id")
    @Mapping(target = "storeName", source = "entity.store.name")
    @Mapping(target = "shiftId", source = "entity.shift.id")
    @Mapping(target = "shiftNumber", source = "entity.shift.shiftNumber")
    @Mapping(target = "cashierId", source = "entity.cashier.id")
    @Mapping(target = "cashierName", source = "entity.cashier", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "status", source = "entity.status")
    @Mapping(target = "subtotalAmount", source = "entity.subtotalAmount")
    @Mapping(target = "discountAmount", source = "entity.discountAmount")
    @Mapping(target = "taxAmount", source = "entity.taxAmount")
    @Mapping(target = "grandTotal", source = "entity.grandTotal")
    @Mapping(target = "fiscalReceiptId", source = "entity.fiscalReceiptId")
    @Mapping(target = "voidReason", source = "entity.voidReason")
    @Mapping(target = "voidedBy", source = "entity.voidedBy.id")
    @Mapping(target = "voidedByName", source = "entity.voidedBy", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "transactedAt", source = "entity.transactedAt")
    @Mapping(target = "items", source = "items")
    @Mapping(target = "payments", source = "payments")
    @Mapping(target = "createdAt", source = "entity.createdAt")
    @Mapping(target = "createdBy", source = "entity.createdBy")
    SaleTransactionResponseDto mapEntityToResponse(SaleTransactionEntity entity,
                                                   List<SaleItemEntity> items,
                                                   List<SalePaymentEntity> payments);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "receiptNumber", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "shift", ignore = true)
    @Mapping(target = "cashier", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "subtotalAmount", ignore = true)
    @Mapping(target = "discountAmount", ignore = true)
    @Mapping(target = "taxAmount", ignore = true)
    @Mapping(target = "grandTotal", ignore = true)
    @Mapping(target = "fiscalReceiptId", ignore = true)
    @Mapping(target = "voidReason", ignore = true)
    @Mapping(target = "voidedBy", ignore = true)
    @Mapping(target = "transactedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    SaleTransactionEntity mapCreateRequestToEntity(CreateSaleRequestDto request);

    default SaleItemEntity toNewSaleItem(SaleTransactionEntity transaction,
                                         StoreProductEntity storeProduct,
                                         String scannedBarcode,
                                         BigDecimal quantity,
                                         BigDecimal unitPrice,
                                         BigDecimal unitCostSnapshot,
                                         BigDecimal discountAmount,
                                         BigDecimal taxRate,
                                         BigDecimal lineTotal,
                                         String actorId) {
        return SaleItemEntity.builder()
                .transaction(transaction)
                .product(storeProduct.getProduct())
                .storeProduct(storeProduct)
                .scannedBarcode(scannedBarcode)
                .quantity(quantity)
                .returnedQuantity(BigDecimal.ZERO)
                .unitPrice(unitPrice)
                .unitCostSnapshot(unitCostSnapshot)
                .discountAmount(discountAmount)
                .taxRate(taxRate)
                .lineTotal(lineTotal)
                .createdBy(actorId)
                .build();
    }

    default SalePaymentEntity toNewSalePayment(SaleTransactionEntity transaction,
                                               SalePaymentRequestDto request,
                                               BigDecimal tenderedAmount,
                                               BigDecimal changeAmount,
                                               String externalReference,
                                               Instant paidAt,
                                               String actorId) {
        return SalePaymentEntity.builder()
                .transaction(transaction)
                .paymentMethod(request.paymentMethod())
                .amount(request.amount())
                .tenderedAmount(tenderedAmount)
                .changeAmount(changeAmount)
                .externalReference(externalReference)
                .paidAt(paidAt)
                .createdBy(actorId)
                .build();
    }

    default DeductStockRequestDto toSaleDeductStockRequest(SaleTransactionEntity transaction, SaleItemEntity item) {
        return new DeductStockRequestDto(
                transaction.getStore().getId(),
                item.getProduct().getId(),
                item.getQuantity(),
                null,
                false,
                StockMovementType.POS_SALE,
                StockReferenceType.POS_SALE,
                transaction.getId(),
                "POS satışı: " + transaction.getReceiptNumber()
        );
    }

    default RestoreStockRequestDto toVoidRestoreRequest(SaleTransactionEntity transaction, SaleItemEntity item) {
        return new RestoreStockRequestDto(
                transaction.getStore().getId(),
                item.getProduct().getId(),
                item.getQuantity(),
                StockReferenceType.POS_SALE,
                transaction.getId(),
                List.of(),
                StockMovementType.POS_RETURN,
                StockReferenceType.POS_SALE,
                transaction.getId(),
                "Çek ləğvi: " + transaction.getReceiptNumber()
        );
    }

    @Named("formatEmployeeName")
    default String formatEmployeeName(EmployeeEntity employee) {
        if (employee == null) {
            return null;
        }
        return employee.getFirstName() + " " + employee.getLastName();
    }

}
