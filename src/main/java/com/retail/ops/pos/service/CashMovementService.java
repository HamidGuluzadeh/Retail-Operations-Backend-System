package com.retail.ops.pos.service;

import com.retail.ops.pos.dto.request.CreateCashMovementRequestDto;
import com.retail.ops.pos.dto.response.CashMovementResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CashMovementService {

    Page<CashMovementResponseDto> getMovementsByShift(String shiftId, Pageable pageable);

    CashMovementResponseDto createMovement(CreateCashMovementRequestDto request);

}
