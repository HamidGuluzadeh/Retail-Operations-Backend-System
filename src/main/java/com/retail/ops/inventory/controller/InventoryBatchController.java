package com.retail.ops.inventory.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.inventory.dto.request.UpdateBatchStatusRequestDto;
import com.retail.ops.inventory.dto.response.InventoryBatchResponseDto;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.inventory.service.InventoryBatchService;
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
@RequestMapping("/api/v1/inventory-batches")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Inventory Batch Controller", description = "Partiya uçotu, FEFO izləməsi və son istifadə tarixinə nəzarət")
public class InventoryBatchController {
    InventoryBatchService inventoryBatchService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə partiyaların siyahısı",
            description = "Mağazadakı partiyaları məhsul ID-si, partiya statusu və partiya nömrəsi/SKU axtarışı ilə qaytarır.")
    public ResponseEntity<SuccessDto<Page<InventoryBatchResponseDto>>> getBatches(@PathVariable String storeId,
                                                                                  @RequestParam(required = false) String productId,
                                                                                  @RequestParam(required = false) BatchStatus status,
                                                                                  @RequestParam(required = false) String query,
                                                                                  @PageableDefault(size = 20) Pageable pageable) {
        Page<InventoryBatchResponseDto> response = inventoryBatchService.getBatches(storeId, productId, status, query, pageable);
        SuccessDto<Page<InventoryBatchResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{batchId}")
    @Operation(summary = "ID üzrə partiya məlumatları",
            description = "Verilmiş partiya ID-si üzrə istehsal tarixi, son istifadə tarixi, ilkin və qalıq miqdar məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<InventoryBatchResponseDto>> getBatchById(@PathVariable String batchId) {
        InventoryBatchResponseDto response = inventoryBatchService.getBatchById(batchId);
        SuccessDto<InventoryBatchResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{batchId}/status")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Partiya statusunun yenilənməsi",
            description = "Keyfiyyət nəzarəti və ya bloklama məqsədilə partiyanın statusunu yeniləyir.")
    public ResponseEntity<SuccessDto<InventoryBatchResponseDto>> updateBatchStatus(@PathVariable String batchId,
                                                                                   @RequestBody @Valid UpdateBatchStatusRequestDto request) {
        InventoryBatchResponseDto response = inventoryBatchService.updateBatchStatus(batchId, request);
        SuccessDto<InventoryBatchResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/refresh-expiry")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Partiyaların son istifadə tarixi statuslarının yenilənməsi",
            description = "Bütün aktiv partiyaları yoxlayaraq vaxtı bitənləri EXPIRED, göstərilən gün həddinə düşənləri isə EXPIRING_SOON statusuna keçirir.")
    public ResponseEntity<SuccessDto<Integer>> refreshBatchExpiryStatuses(@RequestParam(defaultValue = "7") int daysThreshold) {
        Integer response = inventoryBatchService.refreshBatchExpiryStatuses(daysThreshold);
        SuccessDto<Integer> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}