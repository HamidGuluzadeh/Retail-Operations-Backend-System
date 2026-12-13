package com.retail.ops.pos.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.common.pdf.PaperFormat;
import com.retail.ops.common.pdf.PdfResponses;
import com.retail.ops.pos.dto.request.CreateSaleRequestDto;
import com.retail.ops.pos.dto.request.VoidSaleRequestDto;
import com.retail.ops.pos.dto.response.SaleTransactionResponseDto;
import com.retail.ops.pos.model.SaleStatus;
import com.retail.ops.pos.service.PosDocumentService;
import com.retail.ops.pos.service.SaleTransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@RequestMapping("/api/v1/sales")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Sale Transaction Controller", description = "POS satış çeklərinin yaradılması, axtarışı və ləğvi (void)")
public class SaleTransactionController {
    SaleTransactionService saleTransactionService;
    PosDocumentService posDocumentService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə satış çeklərinin səhifələnmiş siyahısı",
            description = "Status və əməliyyat tarixi aralığı filtrləri əsasında mağazanın satış çeklərini sətir və ödənişləri ilə qaytarır.")
    public ResponseEntity<SuccessDto<Page<SaleTransactionResponseDto>>> getSalesByStore(@PathVariable String storeId,
                                                                                        @RequestParam(required = false) SaleStatus status,
                                                                                        @RequestParam(required = false) Instant fromDate,
                                                                                        @RequestParam(required = false) Instant toDate,
                                                                                        @PageableDefault(size = 20) Pageable pageable) {
        Page<SaleTransactionResponseDto> response = saleTransactionService.getSalesByStore(storeId, status, fromDate, toDate, pageable);
        SuccessDto<Page<SaleTransactionResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/shift/{shiftId}")
    @Operation(summary = "Növbə üzrə satış çekləri",
            description = "Verilmiş kassa növbəsində vurulmuş bütün satış çeklərini səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<SaleTransactionResponseDto>>> getSalesByShift(@PathVariable String shiftId,
                                                                                        @PageableDefault(size = 20) Pageable pageable) {
        Page<SaleTransactionResponseDto> response = saleTransactionService.getSalesByShift(shiftId, pageable);
        SuccessDto<Page<SaleTransactionResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/receipt/{receiptNumber}")
    @Operation(summary = "Çek nömrəsi üzrə satış",
            description = "Unikal çek nömrəsi (RCP) üzrə satışın başlıq, sətir və ödəniş məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SaleTransactionResponseDto>> getSaleByReceiptNumber(@PathVariable String receiptNumber) {
        SaleTransactionResponseDto response = saleTransactionService.getSaleByReceiptNumber(receiptNumber);
        SuccessDto<SaleTransactionResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{transactionId}")
    @Operation(summary = "ID üzrə satış",
            description = "Satış əməliyyatının unikal identifikatoru üzrə tam məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SaleTransactionResponseDto>> getSaleById(@PathVariable String transactionId) {
        SaleTransactionResponseDto response = saleTransactionService.getSaleById(transactionId);
        SuccessDto<SaleTransactionResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{transactionId}/pdf")
    @Operation(summary = "Satış çeki (PDF)",
            description = "Satış çekini PDF formatında qaytarır. Defolt format kassa printerinin 80 mm lent kağızıdır (THERMAL_80MM), "
                    + "A4 də seçilə bilər. Ləğv edilmiş çekdə 'LƏĞV EDİLİB' qeydi, qaytarma olunmuş çekdə qaytarılan miqdarlar göstərilir. "
                    + "download=true olduqda fayl endirilir, əks halda brauzerdə açılır.")
    @ApiResponse(responseCode = "200", description = "PDF sənədi",
            content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> getSaleReceiptPdf(@PathVariable String transactionId,
                                                    @RequestParam(defaultValue = "THERMAL_80MM") PaperFormat format,
                                                    @RequestParam(defaultValue = "false") boolean download) {
        return PdfResponses.of(posDocumentService.generateSaleReceipt(transactionId, format), download);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'CASHIER')")
    @Operation(summary = "Yeni satış çekinin vurulması",
            description = "Açıq növbədə məhsulları mağaza qiymətləri ilə hesablayır, endirim və ƏDV-ni tətbiq edir, ödənişləri yoxlayır, stoku FEFO üzrə silir və növbə cəmlərini yeniləyir.")
    public ResponseEntity<SuccessDto<SaleTransactionResponseDto>> createSale(@RequestBody @Valid CreateSaleRequestDto request) {
        SaleTransactionResponseDto response = saleTransactionService.createSale(request);
        SuccessDto<SaleTransactionResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PatchMapping("/{transactionId}/void")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Satış çekinin ləğvi (void)",
            description = "Açıq növbəyə aid, qaytarması olmayan COMPLETED çeki ləğv edir: stoku geri qaytarır və növbə cəmlərini azaldır.")
    public ResponseEntity<SuccessDto<SaleTransactionResponseDto>> voidSale(@PathVariable String transactionId,
                                                                           @RequestBody @Valid VoidSaleRequestDto request) {
        SaleTransactionResponseDto response = saleTransactionService.voidSale(transactionId, request);
        SuccessDto<SaleTransactionResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}
