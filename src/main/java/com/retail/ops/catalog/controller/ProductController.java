package com.retail.ops.catalog.controller;

import com.retail.ops.catalog.dto.request.AddBarcodeRequestDto;
import com.retail.ops.catalog.dto.request.CreateProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductPriceRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductRequestDto;
import com.retail.ops.catalog.dto.response.ProductResponseDto;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.service.ProductService;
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
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Product Controller", description = "Mərkəzi məhsul kataloqu SKU, qiymət siyasəti və barkodların idarə edilməsi")
public class ProductController {
    ProductService productService;

    @GetMapping
    @Operation(summary = "Məhsulların səhifələnmiş siyahısı",
            description = "SKU, kateqoriya, brend və status filtrləri ilə səhifələnmiş məhsul siyahısını barkodları ilə birlikdə qaytarır.")
    public ResponseEntity<SuccessDto<Page<ProductResponseDto>>> getProducts(@RequestParam(required = false) String keyword,
                                                                            @RequestParam(required = false) String categoryId,
                                                                            @RequestParam(required = false) String brand,
                                                                            @RequestParam(required = false) ProductStatus status,
                                                                            @PageableDefault(size = 20) Pageable pageable) {
        Page<ProductResponseDto> response = productService.getProducts(keyword, categoryId, brand, status, pageable);
        SuccessDto<Page<ProductResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{productId}")
    @Operation(summary = "ID üzrə məhsul kartı",
            description = "İdentifikator üzrə məhsulun bütün texniki, maliyyə və barkod məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> getProductById(@PathVariable String productId) {
        ProductResponseDto response = productService.getProductById(productId);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/sku/{sku}")
    @Operation(summary = "SKU kodu üzrə məhsul kartı",
            description = "Unikal daxili anbar/kataloq kodu (SKU) üzrə məhsul kartını və ona bağlı barkodları gətirir.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> getProductBySku(@PathVariable String sku) {
        ProductResponseDto response = productService.getProductBySku(sku);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/barcode/{barcode}")
    @Operation(summary = "Barkod üzrə məhsul axtarışı",
            description = "İstənilən barkod növü (EAN-13, EAN-8, UPC-A, WEIGHT_PLU, INTERNAL) üzrə uyğun mərkəzi məhsul kartını tapır.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> getProductByBarcode(@PathVariable String barcode) {
        ProductResponseDto response = productService.getProductByBarcode(barcode);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Yeni SKU məhsul kartının yaradılması",
            description = "Marja, soyuq zəncir yararlılıq müddəti və barkod unikallığı yoxlanılaraq yeni məhsul yaradır.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> createProduct(@RequestBody @Valid CreateProductRequestDto request) {
        ProductResponseDto response = productService.createProduct(request);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{productId}")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Məhsulun əsas parametrlərinin yenilənməsi",
            description = "Məhsulun adı, təsviri, kateqoriyası, brendi, saxlama şəraiti, yararlılıq müddəti və ƏDV dərəcəsini yeniləyir.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> updateProduct(@PathVariable String productId,
                                                                        @RequestBody @Valid UpdateProductRequestDto request) {
        ProductResponseDto response = productService.updateProduct(productId, request);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{productId}/price")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Maya dəyəri və baza satış qiymətinin yenilənməsi",
            description = "Məhsulun maya dəyərini və mərkəzi baza satış qiymətini marja tələbinə uyğun olaraq yeniləyir.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> updateProductPrice(@PathVariable String productId,
                                                                             @RequestBody @Valid UpdateProductPriceRequestDto request) {
        ProductResponseDto response = productService.updateProductPrice(productId, request);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{productId}/status")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Məhsul statusunun dəyişdirilməsi",
            description = "Məhsulun həyat dövrü statusunu dəyişir. ACTIVE üçün aktiv kateqoriya və ən azı 1 barkod tələb olunur.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> updateStatus(@PathVariable String productId,
                                                                       @RequestParam ProductStatus newStatus) {
        ProductResponseDto response = productService.updateStatus(productId, newStatus);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{productId}/barcodes")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Məhsula yeni barkod əlavə edilməsi",
            description = "Məhsula sistem üzrə unikal yeni barkod əlavə edir.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> addBarcode(@PathVariable String productId,
                                                                     @RequestBody @Valid AddBarcodeRequestDto request) {
        ProductResponseDto response = productService.addBarcode(productId, request);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{productId}/barcodes/{barcodeId}/primary")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Əsas (primary) barkodun təyin edilməsi",
            description = "Məhsula bağlı mövcud barkodlardan birini əsas barkod kimi işarələyir və əvvəlki əsas barkodun statusunu sıfırlayır.")
    public ResponseEntity<SuccessDto<ProductResponseDto>> setPrimaryBarcode(@PathVariable String productId,
                                                                            @PathVariable String barcodeId) {
        ProductResponseDto response = productService.setPrimaryBarcode(productId, barcodeId);
        SuccessDto<ProductResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @DeleteMapping("/{productId}/barcodes/{barcodeId}")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Məhsuldan barkodun silinməsi",
            description = "Göstərilən barkodu məhsuldan silir. ACTIVE statuslu məhsulun sonuncu barkodu silinə bilməz")
    public ResponseEntity<Void> removeBarcode(@PathVariable String productId, @PathVariable String barcodeId) {
        productService.removeBarcode(productId, barcodeId);
        return ResponseEntity.noContent().build();
    }
}
