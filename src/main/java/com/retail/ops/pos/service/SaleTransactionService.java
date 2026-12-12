package com.retail.ops.pos.service;

import com.retail.ops.pos.dto.request.CreateSaleRequestDto;
import com.retail.ops.pos.dto.request.VoidSaleRequestDto;
import com.retail.ops.pos.dto.response.SaleTransactionResponseDto;
import com.retail.ops.pos.model.SaleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface SaleTransactionService {

    Page<SaleTransactionResponseDto> getSalesByStore(String storeId, SaleStatus status, Instant from,
                                                     Instant to, Pageable pageable);

    Page<SaleTransactionResponseDto> getSalesByShift(String shiftId, Pageable pageable);

    SaleTransactionResponseDto getSaleByReceiptNumber(String receiptNumber);

    SaleTransactionResponseDto getSaleById(String transactionId);

    SaleTransactionResponseDto createSale(CreateSaleRequestDto request);

    SaleTransactionResponseDto voidSale(String transactionId, VoidSaleRequestDto request);

}
