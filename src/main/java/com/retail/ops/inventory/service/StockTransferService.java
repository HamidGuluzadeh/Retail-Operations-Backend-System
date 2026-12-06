package com.retail.ops.inventory.service;

import com.retail.ops.inventory.dto.request.*;
import com.retail.ops.inventory.dto.response.StockTransferResponseDto;
import com.retail.ops.inventory.model.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface StockTransferService {

    Page<StockTransferResponseDto> getTransfers(String sourceStoreId, String targetStoreId, TransferStatus status,
            String keyword, Pageable pageable);

    StockTransferResponseDto getTransferById(String transferId);

    StockTransferResponseDto getTransferByNumber(String transferNumber);

    StockTransferResponseDto createTransfer(CreateStockTransferRequestDto request);

    StockTransferResponseDto updateTransfer(String transferId, UpdateStockTransferRequestDto request);

    StockTransferResponseDto addOrUpdateTransferItem(String transferId, StockTransferItemRequestDto request);

    StockTransferResponseDto removeTransferItem(String transferId, String itemId);

    StockTransferResponseDto approveTransfer(String transferId);

    StockTransferResponseDto shipTransfer(String transferId, ShipStockTransferRequestDto request);

    StockTransferResponseDto receiveTransfer(String transferId, ReceiveStockTransferRequestDto request);

    StockTransferResponseDto cancelTransfer(String transferId, String reason);

}
