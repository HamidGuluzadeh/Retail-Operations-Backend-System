package com.retail.ops.pos.service;

import com.retail.ops.pos.dto.request.CreateCashRegisterRequestDto;
import com.retail.ops.pos.dto.request.UpdateCashRegisterRequestDto;
import com.retail.ops.pos.dto.response.CashRegisterResponseDto;
import com.retail.ops.pos.model.RegisterStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CashRegisterService {

    Page<CashRegisterResponseDto> getRegistersByStore(String storeId, Pageable pageable);

    List<CashRegisterResponseDto> getActiveRegistersByStore(String storeId);

    CashRegisterResponseDto getRegisterByStoreAndCode(String storeId, String registerCode);

    CashRegisterResponseDto getRegisterById(String registerId);

    CashRegisterResponseDto createRegister(CreateCashRegisterRequestDto request);

    CashRegisterResponseDto updateRegister(String registerId, UpdateCashRegisterRequestDto request);

    CashRegisterResponseDto changeStatus(String registerId, RegisterStatus status);

}