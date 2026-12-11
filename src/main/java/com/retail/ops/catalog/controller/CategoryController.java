package com.retail.ops.catalog.controller;

import com.retail.ops.catalog.dto.request.CreateCategoryRequestDto;
import com.retail.ops.catalog.dto.request.UpdateCategoryRequestDto;
import com.retail.ops.catalog.dto.response.CategoryResponseDto;
import com.retail.ops.catalog.model.CategoryStatus;
import com.retail.ops.catalog.service.CategoryService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Category Controller", description = "Məhsul kateqoriyalarının idarə edilməsi")
public class CategoryController {
    CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Kateqoriyaların səhifələnmiş siyahısı",
            description = "Kateqoriya kodu və ya adına görə axtarış, üst kateqoriya və status üzrə səhifələnmiş kateqoriya siyahısını qaytarır.")
    public ResponseEntity<SuccessDto<Page<CategoryResponseDto>>> getCategories(@RequestParam(required = false) String keyword,
                                                                               @RequestParam(required = false) String parentId,
                                                                               @RequestParam(required = false) CategoryStatus status,
                                                                               @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        Page<CategoryResponseDto> response = categoryService.getCategories(keyword, parentId, status, pageable);
        SuccessDto<Page<CategoryResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{parentId}/subcategories")
    @Operation(summary = "Alt kateqoriyaların siyahısı",
            description = "Göstərilən üst kateqoriyaya birbaşa bağlı olan bütün alt kateqoriyaları qaytarır.")
    public ResponseEntity<SuccessDto<List<CategoryResponseDto>>> getSubCategories(@PathVariable String parentId) {
        List<CategoryResponseDto> response = categoryService.getSubCategories(parentId);
        SuccessDto<List<CategoryResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{categoryId}")
    @Operation(summary = "ID üzrə kateqoriya məlumatları",
            description = "İdentifikator üzrə kateqoriyanın və onun üst kateqoriyasının detal məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<CategoryResponseDto>> getCategoryById(@PathVariable String categoryId) {
        CategoryResponseDto response = categoryService.getCategoryById(categoryId);
        SuccessDto<CategoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Kod üzrə kateqoriya məlumatları",
            description = "ERP sistemindəki kateqoriya kodu üzrə kateqoriya məlumatlarını gətirir.")
    public ResponseEntity<SuccessDto<CategoryResponseDto>> getCategoryByCode(@PathVariable String code) {
        CategoryResponseDto response = categoryService.getCategoryByCode(code);
        SuccessDto<CategoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Yeni kateqoriya yaradılması",
            description = "Unikal kod, ad və istəyə bağlı ACTIVE statuslu üst kateqoriya ilə yeni məhsul kateqoriyası yaradır.")
    public ResponseEntity<SuccessDto<CategoryResponseDto>> createCategory(@RequestBody @Valid CreateCategoryRequestDto request) {
        CategoryResponseDto response = categoryService.createCategory(request);
        SuccessDto<CategoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{categoryId}")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Kateqoriya məlumatlarının yenilənməsi",
            description = "Kateqoriyanın adını və üst kateqoriya bağlantısını yeniləyir.")
    public ResponseEntity<SuccessDto<CategoryResponseDto>> updateCategory(@PathVariable String categoryId,
                                                                          @RequestBody @Valid UpdateCategoryRequestDto request) {
        CategoryResponseDto response = categoryService.updateCategory(categoryId, request);
        SuccessDto<CategoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{categoryId}/status")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Kateqoriya statusunun dəyişdirilməsi",
            description = "Kateqoriyanın statusunu (ACTIVE, INACTIVE, ARCHIVED) yeniləyir.")
    public ResponseEntity<SuccessDto<CategoryResponseDto>> updateStatus(@PathVariable String categoryId,
                                                                        @RequestParam CategoryStatus newStatus) {
        CategoryResponseDto response = categoryService.updateStatus(categoryId, newStatus);
        SuccessDto<CategoryResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}
