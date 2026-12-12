package com.retail.ops.pos.service;

import com.retail.ops.pos.dto.request.CreateSaleReturnRequestDto;
import com.retail.ops.pos.dto.response.SaleReturnResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SaleReturnService {

    Page<SaleReturnResponseDto> getReturnsByStore(String storeId, Pageable pageable);

    Page<SaleReturnResponseDto> getReturnsByShift(String shiftId, Pageable pageable);

    List<SaleReturnResponseDto> getReturnsByOriginalTransaction(String transactionId);

    SaleReturnResponseDto getReturnByNumber(String returnNumber);

    SaleReturnResponseDto getReturnById(String returnId);

    SaleReturnResponseDto processReturn(CreateSaleReturnRequestDto request);

}
