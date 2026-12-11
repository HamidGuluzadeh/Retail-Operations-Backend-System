package com.retail.ops.supply.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.supply.dto.request.CreatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.request.PurchaseOrderItemRequestDto;
import com.retail.ops.supply.dto.request.UpdatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.response.PurchaseOrderResponseDto;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import com.retail.ops.supply.service.PurchaseOrderService;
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
@RequestMapping("/api/v1/purchase-orders")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Purchase Order Controller", description = "Təchizatçılara verilən alış sifarişlərinin yaradılması, redaktəsi, təsdiqi, sifarişə verilməsi və ləğvi")
public class PurchaseOrderController {

    PurchaseOrderService purchaseOrderService;

    @GetMapping
    @Operation(summary = "Alış sifarişlərinin səhifələnmiş siyahısı",
            description = "Təchizatçı, mağaza, status və açar söz filtrləri əsasında alış sifarişlərini qaytarır.")
    public ResponseEntity<SuccessDto<Page<PurchaseOrderResponseDto>>> getPurchaseOrders(@RequestParam(required = false) String supplierId,
                                                                                        @RequestParam(required = false) String storeId,
                                                                                        @RequestParam(required = false) PurchaseOrderStatus status,
                                                                                        @RequestParam(required = false) String keyword,
                                                                                        @PageableDefault(size = 20) Pageable pageable) {
        Page<PurchaseOrderResponseDto> response = purchaseOrderService.getPurchaseOrders(supplierId, storeId, status, keyword, pageable);
        SuccessDto<Page<PurchaseOrderResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/number/{orderNumber}")
    @Operation(summary = "Sifariş nömrəsi üzrə alış sifarişi",
            description = "Unikal alış sifarişi nömrəsi (PO) üzrə sifarişin başlıq məlumatlarını və sətirlərini qaytarır.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> getPurchaseOrderByNumber(@PathVariable String orderNumber) {
        PurchaseOrderResponseDto response = purchaseOrderService.getPurchaseOrderByNumber(orderNumber);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "ID üzrə alış sifarişi",
            description = "Alış sifarişinin unikal identifikatoru üzrə tam məlumatlarını və sətirlərini qaytarır.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> getPurchaseOrderById(@PathVariable String orderId) {
        PurchaseOrderResponseDto response = purchaseOrderService.getPurchaseOrderById(orderId);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Yeni alış sifarişinin yaradılması",
            description = "Aktiv mağaza və aktiv təchizatçı üçün DRAFT statuslu yeni alış sifarişi yaradır.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> createPurchaseOrder(@RequestBody @Valid CreatePurchaseOrderRequestDto request) {
        PurchaseOrderResponseDto response = purchaseOrderService.createPurchaseOrder(request);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{orderId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişinin başlıq məlumatlarının yenilənməsi",
            description = "DRAFT statuslu alış sifarişinin gözlənilən çatdırılma tarixini və qeydlərini yeniləyir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> updatePurchaseOrder(@PathVariable String orderId,
                                                                                    @RequestBody @Valid UpdatePurchaseOrderRequestDto request) {
        PurchaseOrderResponseDto response = purchaseOrderService.updatePurchaseOrder(orderId, request);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{orderId}/items")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişinə yeni məhsul sətrinin əlavə edilməsi",
            description = "DRAFT statuslu alış sifarişinə yeni məhsul sətri əlavə edir və ümumi məbləği yeniləyir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> addPurchaseOrderItem(@PathVariable String orderId,
                                                                                     @RequestBody @Valid PurchaseOrderItemRequestDto request) {
        PurchaseOrderResponseDto response = purchaseOrderService.addPurchaseOrderItem(orderId, request);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{orderId}/items/{itemId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişindəki məhsul sətrinin yenilənməsi",
            description = "DRAFT statuslu alış sifarişində mövcud məhsul sətrinin sifariş miqdarını və vahid maya dəyərini yeniləyir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> updatePurchaseOrderItem(@PathVariable String orderId,
                                                                                        @PathVariable String itemId,
                                                                                        @RequestBody @Valid PurchaseOrderItemRequestDto request) {
        PurchaseOrderResponseDto response = purchaseOrderService.updatePurchaseOrderItem(orderId, itemId, request);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @DeleteMapping("/{orderId}/items/{itemId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişindən məhsul sətrinin silinməsi",
            description = "DRAFT statuslu alış sifarişindən seçilmiş sətri silir (sifarişdə ən azı 1 sətir qalmaq şərtilə) və ümumi məbləği yeniləyir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> removePurchaseOrderItem(@PathVariable String orderId,
                                                                                        @PathVariable String itemId) {
        PurchaseOrderResponseDto response = purchaseOrderService.removePurchaseOrderItem(orderId, itemId);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{orderId}/approve")
    @PreAuthorize("hasRole('HQ_ADMIN')")
    @Operation(summary = "Alış sifarişinin təsdiqlənməsi",
            description = "DRAFT statuslu alış sifarişini təsdiqləyərək APPROVED statusuna keçirir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> approvePurchaseOrder(@PathVariable String orderId) {
        PurchaseOrderResponseDto response = purchaseOrderService.approvePurchaseOrder(orderId);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{orderId}/order")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişinin təchizatçıya göndərilmiş kimi işarələnməsi",
            description = "APPROVED statuslu alış sifarişini ORDERED statusuna keçirərək mal qəbuluna hazır vəziyyətə gətirir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> markAsOrdered(@PathVariable String orderId) {
        PurchaseOrderResponseDto response = purchaseOrderService.markAsOrdered(orderId);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{orderId}/cancel")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Alış sifarişinin ləğv edilməsi",
            description = "Hələ mal qəbulu aparılmamış alış sifarişini ləğv səbəbi ilə CANCELLED statusuna keçirir.")
    public ResponseEntity<SuccessDto<PurchaseOrderResponseDto>> cancelPurchaseOrder(@PathVariable String orderId,
                                                                                    @RequestParam String reason) {
        PurchaseOrderResponseDto response = purchaseOrderService.cancelPurchaseOrder(orderId, reason);
        SuccessDto<PurchaseOrderResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}