package com.retail.ops.catalog.controller;

import com.retail.ops.catalog.dto.request.AssignStoreProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateStoreProductRequestDto;
import com.retail.ops.catalog.dto.response.StoreProductResponseDto;
import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.service.StoreProductService;
import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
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
@RequestMapping("/api/v1/store-products")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Store Product Controller", description = "Mağaza çeşid matrisi, lokal qiymətlər və POS/TSD barkod sorğuları")
public class StoreProductController {
    StoreProductService storeProductService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağazaya təhkim olunmuş məhsulların siyahısı",
            description = "Mağazanın çeşid matrisində olan məhsulları ad axtarışı, kateqoriya və mağaza satış statusuna görə səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<StoreProductResponseDto>>> getStoreProducts(@PathVariable String storeId,
                                                                                      @RequestParam(required = false) String keyword,
                                                                                      @RequestParam(required = false) String categoryId,
                                                                                      @RequestParam(required = false) StoreProductStatus status,
                                                                                      @PageableDefault(size = 20) Pageable pageable) {
        Page<StoreProductResponseDto> response = storeProductService.getStoreProducts(storeId, keyword, categoryId, status, pageable);
        SuccessDto<Page<StoreProductResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{storeProductId}")
    @Operation(summary = "ID 3üzrə mağaza çeşid qeydi",
            description = "Mağaza-məhsul əlaqə identifikatoru üzrə lokal satış qiyməti, baza qiymət və status məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> getStoreProductById(@PathVariable String storeProductId) {
        StoreProductResponseDto response = storeProductService.getStoreProductById(storeProductId);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/{storeId}/product/{productId}")
    @Operation(summary = "Mağaza və SKU ID üzrə çeşid məlumatı",
            description = "Mağaza və mərkəzi məhsul ID cütlüyü üzrə həmin mağazadakı lokal qiymət və çeşid statusunu gətirir.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> getStoreProductByStoreAndProduct(@PathVariable String storeId,
                                                                                                @PathVariable String productId) {
        StoreProductResponseDto response = storeProductService.getStoreProductByStoreAndProduct(storeId, productId);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/store/{storeId}/product/barcode/{barcode}")
    @Operation(summary = "POS/TSD üçün mağazada barkod üzrə qiymət və məhsul sorğusu",
            description = "Kassa və əl terminallarında barkod oxudulduqda mağaza, SKU və lokal çeşid qeydinin aktivliyini yoxlayır.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> getStoreProductByBarcode(@PathVariable String storeId,
                                                                                        @PathVariable String barcode) {
        StoreProductResponseDto response = storeProductService.getStoreProductByBarcode(storeId, barcode);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Məhsulun mağaza çeşidinə əlavə edilməsi",
            description = "Məhsulu mağazanın çeşidinə bağlayır. Lokal satış qiyməti göndərilmədikdə baza satış qiyməti avtomatik tətbiq olunur.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> assignProductToStore(@RequestBody @Valid AssignStoreProductRequestDto request) {
        StoreProductResponseDto response = storeProductService.assignProductToStore(request);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{storeProductId}/price")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mağaza üzrə lokal satış qiymətinin yenilənməsi",
            description = "Mağaza üçün məhsulun lokal satış qiymətini məhsulun maya dəyərindən aşağı olmamaq şərti ilə yeniləyir.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> updateStoreProductPrice(@PathVariable String storeProductId,
                                                                                       @RequestBody @Valid UpdateStoreProductRequestDto request) {
        StoreProductResponseDto response = storeProductService.updateStoreProductPrice(storeProductId, request);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{storeProductId}/status")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mağazada məhsulun satış statusunun dəyişdirilməsi",
            description = "Məhsulun mağazadakı statusunu yeniləyir. Aktivləşdirmə üçün həm mağazanın, həm də mərkəzi SKU-nun ACTIVE olması tələb olunur.")
    public ResponseEntity<SuccessDto<StoreProductResponseDto>> updateStatus(@PathVariable String storeProductId,
                                                                            @RequestParam StoreProductStatus newStatus) {
        StoreProductResponseDto response = storeProductService.updateStatus(storeProductId, newStatus);
        SuccessDto<StoreProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/product/{productId}/sync-base-price")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Mərkəzi baza qiymətinin mağazalara toplu sinxronizasiyası",
            description = "Məhsulun mərkəzi baza satış qiymətini həmin məhsulun satıldığı bütün mağaza qeydlərinə toplu şəkildə tətbiq edir.")
    public ResponseEntity<Void> syncBasePriceToStores(@PathVariable String productId) {
        storeProductService.syncBasePriceToStores(productId);
        return ResponseEntity.ok().build();
    }
}
