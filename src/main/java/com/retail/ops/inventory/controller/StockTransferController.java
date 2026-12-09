package com.retail.ops.inventory.controller;

import com.retail.ops.common.dto.SuccessDto;
import com.retail.ops.common.model.SuccessStatus;
import com.retail.ops.inventory.dto.request.*;
import com.retail.ops.inventory.dto.response.StockTransferResponseDto;
import com.retail.ops.inventory.model.TransferStatus;
import com.retail.ops.inventory.service.StockTransferService;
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
@RequestMapping("/api/v1/stock-transfers")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Stock Transfer Controller", description = "Filiallararası və mərkəzi anbardan mağazalara mal transferi")
public class StockTransferController {
    StockTransferService stockTransferService;

    @GetMapping
    @Operation(summary = "Stok transfer sənədlərinin siyahısı",
            description = "Göndərən mağaza, qəbul edən mağaza, transfer statusu və sənəd nömrəsi üzrə filtrasiya ilə transfer sənədlərini qaytarır.")
    public ResponseEntity<SuccessDto<Page<StockTransferResponseDto>>> getTransfers(@RequestParam(required = false) String sourceStoreId,
                                                                                   @RequestParam(required = false) String targetStoreId,
                                                                                   @RequestParam(required = false) TransferStatus status,
                                                                                   @RequestParam(required = false) String query,
                                                                                   @PageableDefault(size = 20) Pageable pageable) {
        Page<StockTransferResponseDto> response = stockTransferService.getTransfers(sourceStoreId, targetStoreId, status, query, pageable);
        SuccessDto<Page<StockTransferResponseDto>> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/{transferId}")
    @Operation(summary = "ID üzrə transfer sənədi",
            description = "Transfer sənədinin başlığını, mərhələ tarixçəsini və tərkibindəki məhsul sətirlərini qaytarır.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> getTransferById(@PathVariable String transferId) {
        StockTransferResponseDto response = stockTransferService.getTransferById(transferId);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @GetMapping("/number/{transferNumber}")
    @Operation(summary = "Sənəd nömrəsi üzrə transfer sorğusu",
            description = "Unikal transfer nömrəsi üzrə transfer sənədini gətirir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> getTransferByNumber(@PathVariable String transferNumber) {
        StockTransferResponseDto response = stockTransferService.getTransferByNumber(transferNumber);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "Yeni transfer sənədinin yaradılması (DRAFT)",
            description = "Göndərən və qəbul edən aktiv mağazalar arasında ilkin DRAFT statusunda stok transfer sənədi yaradır.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> createTransfer(@RequestBody @Valid CreateStockTransferRequestDto request) {
        StockTransferResponseDto response = stockTransferService.createTransfer(request);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.CREATED);
    }

    @PutMapping("/{transferId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "DRAFT transfer sənədinin qeydlərinin yenilənməsi",
            description = "Hələ təsdiqlənməmiş transfer sənədinin ümumi qeyd sahəsini yeniləyir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> updateTransfer(@PathVariable String transferId,
                                                                               @RequestBody @Valid UpdateStockTransferRequestDto request) {
        StockTransferResponseDto response = stockTransferService.updateTransfer(transferId, request);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{transferId}/items")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "DRAFT transfer sənədinə məhsul əlavə və ya redaktə edilməsi",
            description = "DRAFT statuslu transfer sənədinə yeni məhsul sətri əlavə edir və ya mövcud məhsulun tələb olunan miqdarını yeniləyir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> addOrUpdateTransferItem(@PathVariable String transferId,
                                                                                        @RequestBody @Valid StockTransferItemRequestDto request) {
        StockTransferResponseDto response = stockTransferService.addOrUpdateTransferItem(transferId, request);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @DeleteMapping("/{transferId}/items/{itemId}")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "DRAFT transfer sənədindən məhsul sətrinin silinməsi",
            description = "DRAFT statuslu transfer sənədindən göstərilən məhsul sətrini silir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> removeTransferItem(@PathVariable String transferId,
                                                                                   @PathVariable String itemId) {
        StockTransferResponseDto response = stockTransferService.removeTransferItem(transferId, itemId);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{transferId}/approve")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Transfer sənədinin təsdiqlənməsi (APPROVED)",
            description = "DRAFT transfer sənədini təsdiqləyir və göndərən mağazanın stokunda müvafiq miqdarları rezervasiya edir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> approveTransfer(@PathVariable String transferId) {
        StockTransferResponseDto response = stockTransferService.approveTransfer(transferId);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{transferId}/ship")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "Transferin göndərişə çıxarılması (IN_TRANSIT)",
            description = "APPROVED transfer üzrə rezervasiyanı açır, göndərən mağazanın stokundan FEFO qaydası ilə TRANSFER_OUT çıxışı edir və sənədi IN_TRANSIT statusuna keçirir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> shipTransfer(@PathVariable String transferId,
                                                                             @RequestBody(required = false) @Valid ShipStockTransferRequestDto request) {
        StockTransferResponseDto response = stockTransferService.shipTransfer(transferId, request);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{transferId}/receive")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER', 'STORE_STAFF')")
    @Operation(summary = "Transferin qəbul edilməsi (RECEIVED)",
            description = "IN_TRANSIT statuslu transferi qəbul edən mağazanın anbarına TRANSFER_IN olaraq mədaxil edir, WAC maya dəyərini yeniləyir və sənədi bağlayır.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> receiveTransfer(@PathVariable String transferId,
                                                                                @RequestBody @Valid ReceiveStockTransferRequestDto request) {
        StockTransferResponseDto response = stockTransferService.receiveTransfer(transferId, request);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }

    @PostMapping("/{transferId}/cancel")
    @PreAuthorize("hasAnyRole('HQ_ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Transfer sənədinin ləğv edilməsi (CANCELLED)",
            description = "DRAFT və ya APPROVED statuslu transferi ləğv edir; əgər sənəd APPROVED idisə, göndərən mağazadakı rezervasiyaları avtomatik azad edir.")
    public ResponseEntity<SuccessDto<StockTransferResponseDto>> cancelTransfer(@PathVariable String transferId,
                                                                               @RequestParam String reason) {
        StockTransferResponseDto response = stockTransferService.cancelTransfer(transferId, reason);
        SuccessDto<StockTransferResponseDto> successDto = new SuccessDto<>(SuccessStatus.SUCCESS, response);
        return new ResponseEntity<>(successDto, HttpStatus.OK);
    }
}