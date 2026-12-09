package com.retail.ops.inventory.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.inventory.dto.request.AdjustStockRequestDto;
import com.retail.ops.inventory.dto.request.UpdateStockThresholdsRequestDto;
import com.retail.ops.inventory.dto.response.StoreInventoryResponseDto;
import com.retail.ops.inventory.service.StoreInventoryService;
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
@RequestMapping("/api/v1/store-inventories")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Store Inventory Controller", description = "Mağaza üzrə real vaxt stok qalıqları, minimum/maksimum hədlər və manual korreksiyalar")
public class StoreInventoryController {
    StoreInventoryService storeInventoryService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə stok qalıqlarının siyahısı",
            description = "Mağazadakı bütün məhsulların fiziki, rezervasiya olunmuş və sərbəst qalıqlarını SKU/ad axtarışı, kateqoriya və minimum hədd filtrləri ilə qaytarır.")
    public ResponseEntity<SuccessDto<Page<StoreInventoryResponseDto>>> getStoreInventories(@PathVariable String storeId,
                                                                                           @RequestParam(required = false) String query,
                                                                                           @RequestParam(required = false) String categoryId,
                                                                                           @RequestParam(defaultValue = "false") boolean lowStockOnly,
                                                                                           @PageableDefault(size = 20) Pageable pageable) {
        Page<StoreInventoryResponseDto> response = storeInventoryService.getStoreInventories(storeId, query, categoryId, lowStockOnly, pageable);
        SuccessDto<Page<StoreInventoryResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{storeInventoryId}")
    @Operation(summary = "ID üzrə stok qeydi",
            description = "Stok qeydinin unikal identifikatoru üzrə qalıq, orta çəkili maya dəyəri və son sayım tarixini qaytarır.")
    public ResponseEntity<SuccessDto<StoreInventoryResponseDto>> getStoreInventoryById(@PathVariable String storeInventoryId) {
        StoreInventoryResponseDto response = storeInventoryService.getStoreInventoryById(storeInventoryId);
        SuccessDto<StoreInventoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/{storeId}/product/{productId}")
    @Operation(summary = "Mağaza və məhsul ID üzrə stok qeydi",
            description = "Verilmiş mağaza və məhsul ID cütlüyü üzrə cari stok vəziyyətini və sərbəst qalığı qaytarır.")
    public ResponseEntity<SuccessDto<StoreInventoryResponseDto>> getStoreInventoryByStoreAndProduct(@PathVariable String storeId,
                                                                                                    @PathVariable String productId) {
        StoreInventoryResponseDto response = storeInventoryService.getStoreInventoryByStoreAndProduct(storeId, productId);
        SuccessDto<StoreInventoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{storeInventoryId}/thresholds")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Minimum və maksimum stok hədlərinin yenilənməsi",
            description = "Avtomatik sifariş və qalıq xəbərdarlığı üçün məhsulun mağazadakı minimum və maksimum stok hədlərini yeniləyir.")
    public ResponseEntity<SuccessDto<StoreInventoryResponseDto>> updateThresholds(@PathVariable String storeInventoryId,
                                                                                  @RequestBody @Valid UpdateStockThresholdsRequestDto request) {
        StoreInventoryResponseDto response = storeInventoryService.updateThresholds(storeInventoryId, request);
        SuccessDto<StoreInventoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Manual stok korreksiyası və silinmə əməliyyatı",
            description = "İnventarizasiya fərqi, zədələnmə, yararlılıq müddəti bitməsi və ya manual artım/azalma əməliyyatlarını icra edir.")
    public ResponseEntity<SuccessDto<StoreInventoryResponseDto>> adjustStock(@RequestBody @Valid AdjustStockRequestDto request) {
        StoreInventoryResponseDto response = storeInventoryService.adjustStock(request);
        SuccessDto<StoreInventoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }
}