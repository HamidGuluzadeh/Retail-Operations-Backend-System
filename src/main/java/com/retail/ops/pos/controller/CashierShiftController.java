package com.retail.ops.pos.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.pos.dto.request.CloseShiftRequestDto;
import com.retail.ops.pos.dto.request.OpenShiftRequestDto;
import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.service.CashierShiftService;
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

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/cashier-shifts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Cashier Shift Controller", description = "Kassir növbələrinin açılması, bağlanması (Z-hesabat) və kassa fərqlərinin təsdiqi")
public class CashierShiftController {
    CashierShiftService cashierShiftService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə kassa növbələrinin səhifələnmiş siyahısı",
            description = "Status və açılış tarixi aralığı filtrləri əsasında mağazanın kassa növbələrini qaytarır.")
    public ResponseEntity<SuccessDto<Page<CashierShiftResponseDto>>> getShiftsByStore(@PathVariable String storeId,
                                                                                      @RequestParam(required = false) ShiftStatus status,
                                                                                      @RequestParam(required = false) Instant fromDate,
                                                                                      @RequestParam(required = false) Instant toDate,
                                                                                      @PageableDefault(size = 20) Pageable pageable) {
        Page<CashierShiftResponseDto> response = cashierShiftService.getShiftsByStore(storeId, status, fromDate, toDate, pageable);
        SuccessDto<Page<CashierShiftResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/register/{registerId}/open")
    @Operation(summary = "Kassa üzrə açıq növbə",
            description = "Kassada hazırda açıq olan növbəni qaytarır.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> getOpenShiftByRegister(@PathVariable String registerId) {
        CashierShiftResponseDto response = cashierShiftService.getOpenShiftByRegister(registerId);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/cashier/{cashierId}/open")
    @Operation(summary = "Kassir üzrə açıq növbə",
            description = "Kassirin hazırda açıq olan növbəsini qaytarır.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> getOpenShiftByCashier(@PathVariable String cashierId) {
        CashierShiftResponseDto response = cashierShiftService.getOpenShiftByCashier(cashierId);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{shiftId}")
    @Operation(summary = "ID üzrə kassa növbəsi",
            description = "Növbənin açılış qalığı, satış/qaytarma cəmləri, gözlənilən və sayılan nağd pul məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> getShiftById(@PathVariable String shiftId) {
        CashierShiftResponseDto response = cashierShiftService.getShiftById(shiftId);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/open")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'CASHIER')")
    @Operation(summary = "Yeni kassa növbəsinin açılması",
            description = "Aktiv mağazanın aktiv kassasında, aktiv kassir üçün açılış nağd qalığı ilə yeni OPEN statuslu növbə açır.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> openShift(@RequestBody @Valid OpenShiftRequestDto request) {
        CashierShiftResponseDto response = cashierShiftService.openShift(request);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{shiftId}/close")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'CASHIER')")
    @Operation(summary = "Kassa növbəsinin bağlanması",
            description = "Sayılan nağd pulu gözlənilən məbləğlə müqayisə edir.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> closeShift(@PathVariable String shiftId,
                                                                          @RequestBody @Valid CloseShiftRequestDto request) {
        CashierShiftResponseDto response = cashierShiftService.closeShift(shiftId, request);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{shiftId}/approve-discrepancy")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Kassa fərqinin təsdiqlənməsi",
            description = "DISCREPANCY_REVIEW statuslu növbənin kassa fərqini izahat qeydi ilə təsdiqləyərək növbəni CLOSED statusuna keçirir.")
    public ResponseEntity<SuccessDto<CashierShiftResponseDto>> approveShiftDiscrepancy(@PathVariable String shiftId,
                                                                                       @RequestParam String resolutionNotes) {
        CashierShiftResponseDto response = cashierShiftService.approveShiftDiscrepancy(shiftId, resolutionNotes);
        SuccessDto<CashierShiftResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}
