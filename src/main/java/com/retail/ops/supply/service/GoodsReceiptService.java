package com.retail.ops.supply.service;

import com.retail.ops.supply.dto.request.*;
import com.retail.ops.supply.dto.response.GoodsReceiptResponseDto;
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

    GoodsReceiptResponseDto createGoodsReceipt(CreateGoodsReceiptRequestDto request);

    GoodsReceiptResponseDto updateGoodsReceipt(String receiptId, UpdateGoodsReceiptRequestDto request);

    GoodsReceiptResponseDto addGoodsReceiptItem(String receiptId, GoodsReceiptItemRequestDto request);

    GoodsReceiptResponseDto updateGoodsReceiptItem(String receiptId, String itemId, GoodsReceiptItemRequestDto request);

    GoodsReceiptResponseDto removeGoodsReceiptItem(String receiptId, String itemId);

    GoodsReceiptResponseDto completeGoodsReceipt(String receiptId);

    GoodsReceiptResponseDto cancelGoodsReceipt(String receiptId, String reason);

}