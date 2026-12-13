package com.retail.ops.pos.mapper;

import com.retail.ops.inventory.dto.request.RestoreStockRequestDto;
import com.retail.ops.inventory.dto.request.ReturnWriteOffRequestDto;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.pos.dto.request.CreateSaleReturnRequestDto;
import com.retail.ops.pos.dto.response.SaleReturnItemResponseDto;
import com.retail.ops.pos.dto.response.SaleReturnResponseDto;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.entity.SaleItemEntity;
import com.retail.ops.pos.entity.SaleReturnEntity;
import com.retail.ops.pos.entity.SaleReturnItemEntity;
import com.retail.ops.pos.entity.SaleTransactionEntity;
import com.retail.ops.pos.model.ReturnDisposition;
import com.retail.ops.staff.entity.EmployeeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SaleReturnMapper {

    @Mapping(target = "saleItemId", source = "saleItem.id")
    @Mapping(target = "productId", source = "product.id")
    @Mapping(target = "productSku", source = "product.sku")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    SaleReturnItemResponseDto mapItemEntityToResponse(SaleReturnItemEntity entity);

    List<SaleReturnItemResponseDto> mapItemEntitiesToResponses(List<SaleReturnItemEntity> entities);

    @Mapping(target = "id", source = "entity.id")
    @Mapping(target = "returnNumber", source = "entity.returnNumber")
    @Mapping(target = "originalTransactionId", source = "entity.originalTransaction.id")
    @Mapping(target = "originalReceiptNumber", source = "entity.originalTransaction.receiptNumber")
    @Mapping(target = "storeId", source = "entity.store.id")
    @Mapping(target = "storeName", source = "entity.store.name")
    @Mapping(target = "shiftId", source = "entity.shift.id")
    @Mapping(target = "shiftNumber", source = "entity.shift.shiftNumber")
    @Mapping(target = "processedBy", source = "entity.processedBy.id")
    @Mapping(target = "processedByName", source = "entity.processedBy", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "approvedBy", source = "entity.approvedBy.id")
    @Mapping(target = "approvedByName", source = "entity.approvedBy", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "refundMethod", source = "entity.refundMethod")
    @Mapping(target = "totalRefundAmount", source = "entity.totalRefundAmount")
    @Mapping(target = "reason", source = "entity.reason")
    @Mapping(target = "notes", source = "entity.notes")
    @Mapping(target = "returnedAt", source = "entity.returnedAt")
    @Mapping(target = "items", source = "items")
    @Mapping(target = "createdAt", source = "entity.createdAt")
    @Mapping(target = "createdBy", source = "entity.createdBy")
    SaleReturnResponseDto mapEntityToResponse(SaleReturnEntity entity, List<SaleReturnItemEntity> items);

    default SaleReturnEntity toNewSaleReturn(CreateSaleReturnRequestDto request,
                                             SaleTransactionEntity originalTransaction,
                                             CashierShiftEntity shift,
                                             EmployeeEntity processedBy,
                                             EmployeeEntity approvedBy,
                                             String returnNumber,
                                             String notes,
                                             Instant returnedAt,
                                             String actorId) {
        return SaleReturnEntity.builder()
                .returnNumber(returnNumber)
                .originalTransaction(originalTransaction)
                .store(originalTransaction.getStore())
                .shift(shift)
                .processedBy(processedBy)
                .approvedBy(approvedBy)
                .refundMethod(request.refundMethod())
                .totalRefundAmount(BigDecimal.ZERO)
                .reason(request.reason())
                .notes(notes)
                .returnedAt(returnedAt)
                .createdBy(actorId)
                .build();
    }

    default SaleReturnItemEntity toNewSaleReturnItem(SaleReturnEntity saleReturn,
                                                     SaleItemEntity saleItem,
                                                     BigDecimal quantity,
                                                     BigDecimal refundAmount,
                                                     ReturnDisposition disposition,
                                                     String actorId) {
        return SaleReturnItemEntity.builder()
                .saleReturn(saleReturn)
                .saleItem(saleItem)
                .product(saleItem.getProduct())
                .quantity(quantity)
                .refundAmount(refundAmount)
                .disposition(disposition)
                .createdBy(actorId)
                .build();
    }

    default RestoreStockRequestDto toRestoreRequest(SaleReturnEntity saleReturn, SaleReturnItemEntity item,
                                                    List<String> priorReturnIds) {
        return new RestoreStockRequestDto(
                saleReturn.getStore().getId(),
                item.getProduct().getId(),
                item.getQuantity(),
                StockReferenceType.POS_SALE,
                saleReturn.getOriginalTransaction().getId(),
                priorReturnIds,
                StockMovementType.POS_RETURN,
                StockReferenceType.POS_RETURN,
                saleReturn.getId(),
                "Müştəri qaytarması: " + saleReturn.getReturnNumber()
                        + " (Çek: " + saleReturn.getOriginalTransaction().getReceiptNumber() + ")"
        );
    }

    default ReturnWriteOffRequestDto toWriteOffRequest(SaleReturnEntity saleReturn, SaleReturnItemEntity item,
                                                       StockMovementType writeOffType) {
        return new ReturnWriteOffRequestDto(
                saleReturn.getStore().getId(),
                item.getProduct().getId(),
                item.getQuantity(),
                item.getSaleItem().getUnitCostSnapshot(),
                writeOffType,
                StockReferenceType.POS_RETURN,
                saleReturn.getId(),
                "Yararsız qaytarma silindi: " + saleReturn.getReturnNumber()
                        + " (Çek: " + saleReturn.getOriginalTransaction().getReceiptNumber()
                        + ", Səbəb: " + saleReturn.getReason() + ")"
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
