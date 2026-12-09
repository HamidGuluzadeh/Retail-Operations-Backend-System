package com.retail.ops.inventory.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.inventory.dto.request.StockMovementFilterRequestDto;
import com.retail.ops.inventory.dto.response.StockMovementResponseDto;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.inventory.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/stock-movements")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Stock Movement Controller", description = "Dəyişməz stok hərəkətləri jurnalı (Immutable Audit Ledger)")
public class StockMovementController {
    StockMovementService stockMovementService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə stok hərəkətlərinin jurnalı",
            description = "Məhsul, hərəkət növü, istinad sənəd növü və tarix aralığı üzrə mağazanın bütün stok giriş-çıxış tarixçəsini qaytarır.")
    public ResponseEntity<SuccessDto<Page<StockMovementResponseDto>>> getMovements(@PathVariable String storeId,
                                                                                   @RequestParam(required = false) String productId,
                                                                                   @RequestParam(required = false) StockMovementType movementType,
                                                                                   @RequestParam(required = false) StockReferenceType referenceType,
                                                                                   @RequestParam(required = false) Instant fromDate,
                                                                                   @RequestParam(required = false) Instant toDate,
                                                                                   @PageableDefault(size = 20) Pageable pageable) {
        StockMovementFilterRequestDto filter = new StockMovementFilterRequestDto(
                storeId, productId, movementType, referenceType, fromDate, toDate
        );
        Page<StockMovementResponseDto> response = stockMovementService.getMovements(filter, pageable);
        SuccessDto<Page<StockMovementResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/reference/{referenceType}/{referenceId}")
    @Operation(summary = "İstinad sənədi üzrə stok hərəkətləri",
            description = "Konkret əməliyyat sənədinə bağlı bütün stok hərəkətlərini xronoloji ardıcıllıqla qaytarır.")
    public ResponseEntity<SuccessDto<List<StockMovementResponseDto>>> getMovementsByReference(@PathVariable StockReferenceType referenceType,
                                                                                              @PathVariable String referenceId) {
        List<StockMovementResponseDto> response = stockMovementService.getMovementsByReference(referenceType, referenceId);
        SuccessDto<List<StockMovementResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}