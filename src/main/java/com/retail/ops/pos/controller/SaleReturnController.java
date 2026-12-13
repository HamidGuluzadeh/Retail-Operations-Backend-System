package com.retail.ops.pos.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.common.pdf.PaperFormat;
import com.retail.ops.common.pdf.PdfResponses;
import com.retail.ops.pos.dto.request.CreateSaleReturnRequestDto;
import com.retail.ops.pos.dto.response.SaleReturnResponseDto;
import com.retail.ops.pos.service.PosDocumentService;
import com.retail.ops.pos.service.SaleReturnService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/sale-returns")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Sale Return Controller", description = "Müştəri qaytarmalarının qeydiyyatı, geri ödəniş və stoka bərpa əməliyyatları")
public class SaleReturnController {
    SaleReturnService saleReturnService;
    PosDocumentService posDocumentService;

    @GetMapping("/store/{storeId}")
    @Operation(summary = "Mağaza üzrə qaytarma aktlarının səhifələnmiş siyahısı",
            description = "Verilmiş mağazada qeydə alınmış bütün müştəri qaytarmalarını sətirləri ilə birlikdə qaytarır.")
    public ResponseEntity<SuccessDto<Page<SaleReturnResponseDto>>> getReturnsByStore(@PathVariable String storeId,
                                                                                     @PageableDefault(size = 20) Pageable pageable) {
        Page<SaleReturnResponseDto> response = saleReturnService.getReturnsByStore(storeId, pageable);
        SuccessDto<Page<SaleReturnResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/shift/{shiftId}")
    @Operation(summary = "Növbə üzrə qaytarma aktları",
            description = "Verilmiş kassa növbəsində icra olunmuş bütün qaytarmaları səhifələnmiş şəkildə qaytarır.")
    public ResponseEntity<SuccessDto<Page<SaleReturnResponseDto>>> getReturnsByShift(@PathVariable String shiftId,
                                                                                     @PageableDefault(size = 20) Pageable pageable) {
        Page<SaleReturnResponseDto> response = saleReturnService.getReturnsByShift(shiftId, pageable);
        SuccessDto<Page<SaleReturnResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/transaction/{transactionId}")
    @Operation(summary = "Orijinal satış çeki üzrə qaytarmalar",
            description = "Verilmiş satış çekinə bağlı bütün qaytarma aktlarını yaradılma tarixinə görə azalan sıra ilə qaytarır.")
    public ResponseEntity<SuccessDto<List<SaleReturnResponseDto>>> getReturnsByOriginalTransaction(@PathVariable String transactionId) {
        List<SaleReturnResponseDto> response = saleReturnService.getReturnsByOriginalTransaction(transactionId);
        SuccessDto<List<SaleReturnResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/number/{returnNumber}")
    @Operation(summary = "Akt nömrəsi üzrə qaytarma",
            description = "Unikal qaytarma aktı nömrəsi (RET) üzrə aktın başlıq və sətir məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SaleReturnResponseDto>> getReturnByNumber(@PathVariable String returnNumber) {
        SaleReturnResponseDto response = saleReturnService.getReturnByNumber(returnNumber);
        SuccessDto<SaleReturnResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{returnId}")
    @Operation(summary = "ID üzrə qaytarma aktı",
            description = "Qaytarma aktının unikal identifikatoru üzrə tam məlumatlarını qaytarır.")
    public ResponseEntity<SuccessDto<SaleReturnResponseDto>> getReturnById(@PathVariable String returnId) {
        SaleReturnResponseDto response = saleReturnService.getReturnById(returnId);
        SuccessDto<SaleReturnResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{returnId}/pdf")
    @Operation(summary = "Qaytarma qəbzi (PDF)",
            description = "Qaytarma qəbzini PDF formatında qaytarır: orijinal çek, qaytarılan məhsullar və vəziyyəti, qaytarılan məbləğ, "
                    + "müştəri, kassir və təsdiq edən menecer üçün imza yerləri. Defolt format THERMAL_80MM, A4 də seçilə bilər.")
    @ApiResponse(responseCode = "200", description = "PDF sənədi",
            content = @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> getReturnSlipPdf(@PathVariable String returnId,
                                                   @RequestParam(defaultValue = "THERMAL_80MM") PaperFormat format,
                                                   @RequestParam(defaultValue = "false") boolean download) {
        return PdfResponses.of(posDocumentService.generateReturnSlip(returnId, format), download);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Müştəri qaytarmasının icrası",
            description = "Açıq növbədə orijinal çek üzrə qaytarmanı qeydə alır: proporsional geri ödəniş məbləğini hesablayır, RESTOCKABLE məhsulları satışda çıxılan partiyalara bərpa edir, yararsız məhsulları qaytarma + zayi hərəkəti kimi qeyd edir, növbə və çek statusunu yeniləyir.")
    public ResponseEntity<SuccessDto<SaleReturnResponseDto>> processReturn(@RequestBody @Valid CreateSaleReturnRequestDto request) {
        SaleReturnResponseDto response = saleReturnService.processReturn(request);
        SuccessDto<SaleReturnResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }
}
