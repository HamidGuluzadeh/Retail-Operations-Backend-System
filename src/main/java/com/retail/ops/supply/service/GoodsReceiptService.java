package com.retail.ops.supply.service;

import com.retail.ops.supply.dto.request.CreatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.request.PurchaseOrderItemRequestDto;
import com.retail.ops.supply.dto.request.UpdatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.response.GoodsReceiptResponseDto;
import com.retail.ops.supply.dto.response.PurchaseOrderResponseDto;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface GoodsReceiptService {

    Page<GoodsReceiptResponseDto> getGoodsReceipts(String orderId, String storeId, String supplierId,
                                                   GoodsReceiptStatus status, String keyword, Pageable pageable);

    List<GoodsReceiptResponseDto> getGoodsReceiptsByPurchaseOrder(String orderId);

    GoodsReceiptResponseDto getGoodsReceiptByNumber(String receiptNumber);

    GoodsReceiptResponseDto getGoodsReceiptById(String receiptId);

    PurchaseOrderResponseDto createPurchaseOrder(CreatePurchaseOrderRequestDto request);

    PurchaseOrderResponseDto updatePurchaseOrder(String orderId, UpdatePurchaseOrderRequestDto request);

    PurchaseOrderResponseDto addPurchaseOrderItem(String orderId, PurchaseOrderItemRequestDto request);

    PurchaseOrderResponseDto updatePurchaseOrderItem(String orderId, String itemId, PurchaseOrderItemRequestDto request);

    PurchaseOrderResponseDto removePurchaseOrderItem(String orderId, String itemId);

    PurchaseOrderResponseDto approvePurchaseOrder(String orderId);

    PurchaseOrderResponseDto markAsOrdered(String orderId);

    PurchaseOrderResponseDto cancelPurchaseOrder(String orderId, String reason);

}