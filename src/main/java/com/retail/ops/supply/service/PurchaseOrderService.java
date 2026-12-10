package com.retail.ops.supply.service;

import com.retail.ops.supply.dto.request.CreatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.request.PurchaseOrderItemRequestDto;
import com.retail.ops.supply.dto.request.UpdatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.response.PurchaseOrderResponseDto;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderService {

    Page<PurchaseOrderResponseDto> getPurchaseOrders(String supplierId, String storeId, PurchaseOrderStatus status,
            String keyword, Pageable pageable);

    PurchaseOrderResponseDto getPurchaseOrderByNumber(String orderNumber);

    PurchaseOrderResponseDto getPurchaseOrderById(String orderId);

    PurchaseOrderResponseDto createPurchaseOrder(CreatePurchaseOrderRequestDto request);

    PurchaseOrderResponseDto updatePurchaseOrder(String orderId, UpdatePurchaseOrderRequestDto request);

    PurchaseOrderResponseDto addPurchaseOrderItem(String orderId, PurchaseOrderItemRequestDto request);

    PurchaseOrderResponseDto updatePurchaseOrderItem(String orderId, String itemId, PurchaseOrderItemRequestDto request);

    PurchaseOrderResponseDto removePurchaseOrderItem(String orderId, String itemId);

    PurchaseOrderResponseDto approvePurchaseOrder(String orderId);

    PurchaseOrderResponseDto markAsOrdered(String orderId);

    PurchaseOrderResponseDto cancelPurchaseOrder(String orderId, String reason);

}