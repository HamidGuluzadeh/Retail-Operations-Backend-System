package com.retail.ops.pos.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.pos.dto.request.CreateCashMovementRequestDto;
import com.retail.ops.pos.dto.response.CashMovementResponseDto;
import com.retail.ops.pos.service.CashMovementService;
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
@RequestMapping("/api/v1/cash-movements")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Cash Movement Controller", description = "Növbə daxilində nağd pul hərəkətləri: kassaya mədaxil (FLOAT_IN), seyfə təhvil (SAFE_DROP) və məxaric (PAY_OUT)")
public class CashMovementController {
    CashMovementService cashMovementService;

    @GetMapping("/shift/{shiftId}")
    @Operation(summary = "Növbə üzrə nağd pul hərəkətləri",
            description = "Verilmiş kassa növbəsində icra olunmuş bütün nağd pul hərəkətlərini səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<CashMovementResponseDto>>> getMovementsByShift(@PathVariable String shiftId,
                                                                                         @PageableDefault(size = 20) Pageable pageable) {
        Page<CashMovementResponseDto> response = cashMovementService.getMovementsByShift(shiftId, pageable);
        SuccessDto<Page<CashMovementResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'CASHIER')")
    @Operation(summary = "Yeni nağd pul hərəkətinin qeydiyyatı",
            description = "Açıq növbədə nağd pul hərəkəti qeydə alır və növbənin gözlənilən nağd qalığını yeniləyir. PAY_OUT yalnız menecer tərəfindən icra edilə bilər.")
    public ResponseEntity<SuccessDto<CashMovementResponseDto>> createMovement(@RequestBody @Valid CreateCashMovementRequestDto request) {
        CashMovementResponseDto response = cashMovementService.createMovement(request);
        SuccessDto<CashMovementResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }
}
