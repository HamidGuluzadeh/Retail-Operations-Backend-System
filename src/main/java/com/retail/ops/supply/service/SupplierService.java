package com.retail.ops.supply.service;

import com.retail.ops.supply.dto.request.CreateSupplierRequestDto;
import com.retail.ops.supply.dto.request.UpdateSupplierRequestDto;
import com.retail.ops.supply.dto.response.SupplierResponseDto;
import com.retail.ops.supply.model.SupplierStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SupplierService {

    Page<SupplierResponseDto> getSuppliers(SupplierStatus status, String keyword, Pageable pageable);

    SupplierResponseDto getSupplierById(String supplierId);

    SupplierResponseDto getSupplierByCode(String code);

    SupplierResponseDto createSupplier(CreateSupplierRequestDto request);

    SupplierResponseDto updateSupplier(String supplierId, UpdateSupplierRequestDto request);

    SupplierResponseDto updateSupplierStatus(String supplierId, SupplierStatus newStatus);

}
