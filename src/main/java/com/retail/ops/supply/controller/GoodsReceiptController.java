package com.retail.ops.supply.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.supply.dto.request.CreateGoodsReceiptRequestDto;
import com.retail.ops.supply.dto.request.GoodsReceiptItemRequestDto;
import com.retail.ops.supply.dto.request.UpdateGoodsReceiptRequestDto;
import com.retail.ops.supply.dto.response.GoodsReceiptResponseDto;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import com.retail.ops.supply.service.GoodsReceiptService;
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
@RequestMapping("/api/v1/goods-receipts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Goods Receipt Controller", description = "Alış sifarişləri üzrə mal qəbulu aktlarının yaradılması, redaktəsi, anbara mədaxili və ləğvi")
public class GoodsReceiptController {
    GoodsReceiptService goodsReceiptService;

    @GetMapping
    @Operation(summary = "Mal qəbulu aktlarının səhifələnmiş siyahısı",
            description = "Alış sifarişi, mağaza, təchizatçı, status və açar söz filtrləri əsasında mal qəbulu aktlarını qaytarır.")
    public ResponseEntity<SuccessDto<Page<GoodsReceiptResponseDto>>> getGoodsReceipts(@RequestParam(required = false) String orderId,
                                                                                      @RequestParam(required = false) String storeId,
                                                                                      @RequestParam(required = false) String supplierId,
                                                                                      @RequestParam(required = false) GoodsReceiptStatus status,
                                                                                      @RequestParam(required = false) String keyword,
                                                                                      @PageableDefault(size = 20) Pageable pageable) {
        Page<GoodsReceiptResponseDto> response = goodsReceiptService.getGoodsReceipts(orderId, storeId, supplierId, status, keyword, pageable);
        SuccessDto<Page<GoodsReceiptResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/purchase-order/{orderId}")
    @Operation(summary = "Alış sifarişi üzrə mal qəbulu aktları",
            description = "Verilmiş alış sifarişi ID-sinə bağlı bütün mal qəbulu aktlarını yaradılma tarixinə görə azalan sıra ilə qaytarır.")
    public ResponseEntity<SuccessDto<List<GoodsReceiptResponseDto>>> getGoodsReceiptsByPurchaseOrder(@PathVariable String orderId) {
        List<GoodsReceiptResponseDto> response = goodsReceiptService.getGoodsReceiptsByPurchaseOrder(orderId);
        SuccessDto<List<GoodsReceiptResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/number/{receiptNumber}")
    @Operation(summary = "Akt nömrəsi üzrə mal qəbulu aktı",
            description = "Unikal mal qəbulu aktı nömrəsi (GRN) üzrə aktın başlıq məlumatlarını və məhsul sətirlərini qaytarır.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> getGoodsReceiptByNumber(@PathVariable String receiptNumber) {
        GoodsReceiptResponseDto response = goodsReceiptService.getGoodsReceiptByNumber(receiptNumber);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{receiptId}")
    @Operation(summary = "ID üzrə mal qəbulu aktı",
            description = "Mal qəbulu aktının unikal identifikatoru üzrə tam məlumatlarını və sətirlərini qaytarır.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> getGoodsReceiptById(@PathVariable String receiptId) {
        GoodsReceiptResponseDto response = goodsReceiptService.getGoodsReceiptById(receiptId);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Yeni mal qəbulu aktının yaradılması",
            description = "ORDERED və ya PARTIALLY_RECEIVED statuslu alış sifarişi əsasında DRAFT statuslu yeni mal qəbulu aktı və məhsul sətirlərini yaradır.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> createGoodsReceipt(@RequestBody @Valid CreateGoodsReceiptRequestDto request) {
        GoodsReceiptResponseDto response = goodsReceiptService.createGoodsReceipt(request);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{receiptId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktının başlıq məlumatlarının yenilənməsi",
            description = "DRAFT statuslu mal qəbulu aktının qəbul tarixini, təchizatçı qaimə nömrəsini və qeydlərini yeniləyir.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> updateGoodsReceipt(@PathVariable String receiptId,
                                                                                  @RequestBody @Valid UpdateGoodsReceiptRequestDto request) {
        GoodsReceiptResponseDto response = goodsReceiptService.updateGoodsReceipt(receiptId, request);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{receiptId}/items")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktına yeni məhsul sətrinin əlavə edilməsi",
            description = "DRAFT statuslu mal qəbulu aktına yeni məhsul sətri əlavə edir və ümumi məbləği yenidən hesablayır.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> addGoodsReceiptItem(@PathVariable String receiptId,
                                                                                   @RequestBody @Valid GoodsReceiptItemRequestDto request) {
        GoodsReceiptResponseDto response = goodsReceiptService.addGoodsReceiptItem(receiptId, request);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{receiptId}/items/{itemId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktındakı məhsul sətrinin yenilənməsi",
            description = "DRAFT statuslu mal qəbulu aktında mövcud məhsul sətrinin miqdarını, maya dəyərini, partiya və tarix məlumatlarını yeniləyir.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> updateGoodsReceiptItem(@PathVariable String receiptId,
                                                                                      @PathVariable String itemId,
                                                                                      @RequestBody @Valid GoodsReceiptItemRequestDto request) {
        GoodsReceiptResponseDto response = goodsReceiptService.updateGoodsReceiptItem(receiptId, itemId, request);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @DeleteMapping("/{receiptId}/items/{itemId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktından məhsul sətrinin silinməsi",
            description = "DRAFT statuslu mal qəbulu aktından seçilmiş sətri silir (aktda ən azı 1 sətir qalmaq şərtilə) və ümumi məbləği yeniləyir.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> removeGoodsReceiptItem(@PathVariable String receiptId,
                                                                                      @PathVariable String itemId) {
        GoodsReceiptResponseDto response = goodsReceiptService.removeGoodsReceiptItem(receiptId, itemId);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{receiptId}/complete")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktının təsdiqlənməsi və stoka mədaxil",
            description = "DRAFT statuslu aktı COMPLETED statusuna keçirir, məhsulları mağaza stokuna mədaxil edir və alış sifarişinin qəbul statusunu yeniləyir.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> completeGoodsReceipt(@PathVariable String receiptId) {
        GoodsReceiptResponseDto response = goodsReceiptService.completeGoodsReceipt(receiptId);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PatchMapping("/{receiptId}/cancel")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Mal qəbulu aktının ləğv edilməsi",
            description = "DRAFT statuslu mal qəbulu aktını ləğv səbəbi qeyd olunmaqla CANCELLED statusuna keçirir.")
    public ResponseEntity<SuccessDto<GoodsReceiptResponseDto>> cancelGoodsReceipt(@PathVariable String receiptId,
                                                                                  @RequestParam String reason) {
        GoodsReceiptResponseDto response = goodsReceiptService.cancelGoodsReceipt(receiptId, reason);
        SuccessDto<GoodsReceiptResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}