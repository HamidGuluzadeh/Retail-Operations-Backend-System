package com.retail.ops.pos.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.pos.dto.request.CreateCashRegisterRequestDto;
import com.retail.ops.pos.dto.request.UpdateCashRegisterRequestDto;
import com.retail.ops.pos.dto.response.CashRegisterResponseDto;
import com.retail.ops.pos.model.RegisterStatus;
import com.retail.ops.pos.service.CashRegisterService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/cash-registers")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Cash Register Controller", description = "Mağaza kassa aparatlarının (POS terminallarının) qeydiyyatı, yenilənməsi və status idarəetməsi")
public class CashRegisterController {
    CashRegisterService cashRegisterService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə kassaların səhifələnmiş siyahısı",
            description = "Verilmiş mağazaya aid bütün kassa aparatlarını status fərqi qoymadan səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<CashRegisterResponseDto>>> getRegistersByStore(@PathVariable String storeId,
                                                                                         @PageableDefault(size = 20) Pageable pageable) {
        Page<CashRegisterResponseDto> response = cashRegisterService.getRegistersByStore(storeId, pageable);
        SuccessDto<Page<CashRegisterResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/{storeId}/active")
    @Operation(summary = "Mağaza üzrə aktiv kassalar",
            description = "Verilmiş mağazada növbə açmaq mümkün olan ACTIVE statuslu kassaların siyahısını qaytarır.")
    public ResponseEntity<SuccessDto<List<CashRegisterResponseDto>>> getActiveRegistersByStore(@PathVariable String storeId) {
        List<CashRegisterResponseDto> response = cashRegisterService.getActiveRegistersByStore(storeId);
        SuccessDto<List<CashRegisterResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/{storeId}/code/{registerCode}")
    @Operation(summary = "Mağaza və kassa kodu üzrə kassa",
            description = "Mağaza daxilində unikal kassa kodu üzrə kassa aparatının məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<CashRegisterResponseDto>> getRegisterByStoreAndCode(@PathVariable String storeId,
                                                                                         @PathVariable String registerCode) {
        CashRegisterResponseDto response = cashRegisterService.getRegisterByStoreAndCode(storeId, registerCode);
        SuccessDto<CashRegisterResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{registerId}")
    @Operation(summary = "ID üzrə kassa",
            description = "Kassa aparatının unikal identifikatoru üzrə ətraflı məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<CashRegisterResponseDto>> getRegisterById(@PathVariable String registerId) {
        CashRegisterResponseDto response = cashRegisterService.getRegisterById(registerId);
        SuccessDto<CashRegisterResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Yeni kassanın qeydiyyatı",
            description = "Aktiv mağazada mağaza daxilində unikal kodla ACTIVE statuslu yeni kassa aparatı yaradır.")
    public ResponseEntity<SuccessDto<CashRegisterResponseDto>> createRegister(@RequestBody @Valid CreateCashRegisterRequestDto request) {
        CashRegisterResponseDto response = cashRegisterService.createRegister(request);
        SuccessDto<CashRegisterResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{registerId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Kassa məlumatlarının yenilənməsi",
            description = "Kassanın kodunu, adını, fiskal seriya nömrəsini və statusunu yeniləyir. Açıq növbəsi olan kassa deaktiv edilə bilməz.")
    public ResponseEntity<SuccessDto<CashRegisterResponseDto>> updateRegister(@PathVariable String registerId,
                                                                              @RequestBody @Valid UpdateCashRegisterRequestDto request) {
        CashRegisterResponseDto response = cashRegisterService.updateRegister(registerId, request);
        SuccessDto<CashRegisterResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{registerId}/status")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Kassa statusunun dəyişdirilməsi",
            description = "Kassanın statusunu (ACTIVE, MAINTENANCE, INACTIVE) dəyişir. Açıq növbəsi olan kassa deaktiv edilə bilməz.")
    public ResponseEntity<SuccessDto<CashRegisterResponseDto>> changeStatus(@PathVariable String registerId,
                                                                            @RequestParam RegisterStatus newStatus) {
        CashRegisterResponseDto response = cashRegisterService.changeStatus(registerId, newStatus);
        SuccessDto<CashRegisterResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}
