package com.retail.ops.inventory.service;

import com.retail.ops.inventory.dto.request.StockMovementFilterRequestDto;
import com.retail.ops.inventory.dto.response.StockMovementResponseDto;
import com.retail.ops.inventory.model.StockReferenceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface StockMovementService {

    Page<StockMovementResponseDto> getMovements(StockMovementFilterRequestDto filter, Pageable pageable);

    List<StockMovementResponseDto> getMovementsByReference(StockReferenceType referenceType, String referenceId);

}
