package com.retail.ops.pos.service;

import com.retail.ops.pos.dto.request.CloseShiftRequestDto;
import com.retail.ops.pos.dto.request.OpenShiftRequestDto;
import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.model.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface CashierShiftService {

    Page<CashierShiftResponseDto> getShiftsByStore(String storeId, ShiftStatus status, Instant from,
                                                   Instant to, Pageable pageable);

    CashierShiftResponseDto getOpenShiftByRegister(String registerId);

    CashierShiftResponseDto getOpenShiftByCashier(String cashierId);

    CashierShiftResponseDto getShiftById(String shiftId);

    CashierShiftResponseDto openShift(OpenShiftRequestDto request);

    CashierShiftResponseDto closeShift(String shiftId, CloseShiftRequestDto request);

    CashierShiftResponseDto approveShiftDiscrepancy(String shiftId, String resolutionNotes);

}