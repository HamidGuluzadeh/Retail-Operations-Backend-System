package com.retail.ops.supply.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.supply.dto.request.CreateSupplierRequestDto;
import com.retail.ops.supply.dto.request.UpdateSupplierRequestDto;
import com.retail.ops.supply.dto.response.SupplierResponseDto;
import com.retail.ops.supply.model.SupplierStatus;
import com.retail.ops.supply.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Supplier Controller", description = "Təchizatçıların qeydiyyatı, axtarışı, yenilənməsi və status idarəetməsi")
public class SupplierController {
    SupplierService supplierService;

    @GetMapping
    @Operation(summary = "Təchizatçıların səhifələnmiş siyahısı",
            description = "Status və açar söz (ad, kod, VÖEN, əlaqə şəxsi) filtrləri əsasında təchizatçıları qaytarır.")
    public ResponseEntity<SuccessDto<Page<SupplierResponseDto>>> getSuppliers(@RequestParam(required = false) SupplierStatus status,
                                                                              @RequestParam(required = false) String keyword,
                                                                              @PageableDefault(size = 20) Pageable pageable) {
        Page<SupplierResponseDto> response = supplierService.getSuppliers(status, keyword, pageable);
        SuccessDto<Page<SupplierResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{supplierId}")
    @Operation(summary = "ID üzrə təchizatçı məlumatı",
            description = "Təchizatçının unikal identifikatoru üzrə ətraflı məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SupplierResponseDto>> getSupplierById(@PathVariable String supplierId) {
        SupplierResponseDto response = supplierService.getSupplierById(supplierId);
        SuccessDto<SupplierResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Kod üzrə təchizatçı məlumatı",
            description = "Təchizatçının unikal daxili kodu üzrə məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SupplierResponseDto>> getSupplierByCode(@PathVariable String code) {
        SupplierResponseDto response = supplierService.getSupplierByCode(code);
        SuccessDto<SupplierResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Yeni təchizatçının yaradılması",
            description = "Sistemə yeni təchizatçı əlavə edir və unikal kod/VÖEN yoxlamalarını icra edir.")
    public ResponseEntity<SuccessDto<SupplierResponseDto>> createSupplier(@RequestBody @Valid CreateSupplierRequestDto request) {
        SupplierResponseDto response = supplierService.createSupplier(request);
        SuccessDto<SupplierResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{supplierId}")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Təchizatçı məlumatlarının yenilənməsi",
            description = "Mövcud təchizatçının əlaqə, ünvan, ödəniş şərtləri və rekvizit məlumatlarını yeniləyir.")
    public ResponseEntity<SuccessDto<SupplierResponseDto>> updateSupplier(@PathVariable String supplierId,
                                                                          @RequestBody @Valid UpdateSupplierRequestDto request) {
        SupplierResponseDto response = supplierService.updateSupplier(supplierId, request);
        SuccessDto<SupplierResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{supplierId}/status")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Təchizatçı statusunun dəyişdirilməsi",
            description = "Təchizatçının statusunu (ACTIVE, INACTIVE, BLOCKED) yeniləyir.")
    public ResponseEntity<SuccessDto<SupplierResponseDto>> updateSupplierStatus(@PathVariable String supplierId,
                                                                                @RequestParam SupplierStatus newStatus) {
        SupplierResponseDto response = supplierService.updateSupplierStatus(supplierId, newStatus);
        SuccessDto<SupplierResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}