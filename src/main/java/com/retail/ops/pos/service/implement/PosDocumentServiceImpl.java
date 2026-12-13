package com.retail.ops.pos.service.implement;

import com.retail.ops.common.config.document.DocumentProperties;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.common.pdf.DocumentFormatter;
import com.retail.ops.common.pdf.PaperFormat;
import com.retail.ops.common.pdf.PdfDocument;
import com.retail.ops.common.pdf.PdfRenderService;
import com.retail.ops.common.pdf.QrCodeGenerator;
import com.retail.ops.pos.document.PosDocumentLabels;
import com.retail.ops.pos.dto.projection.PaymentMethodSummary;
import com.retail.ops.pos.dto.projection.SaleStatusSummary;
import com.retail.ops.pos.dto.response.CashMovementResponseDto;
import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.dto.response.SaleItemResponseDto;
import com.retail.ops.pos.dto.response.SaleReturnResponseDto;
import com.retail.ops.pos.dto.response.SaleTransactionResponseDto;
import com.retail.ops.pos.mapper.CashMovementMapper;
import com.retail.ops.pos.model.CashMovementType;
import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.SaleStatus;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashMovementRepository;
import com.retail.ops.pos.repository.SaleItemRepository;
import com.retail.ops.pos.repository.SalePaymentRepository;
import com.retail.ops.pos.repository.SaleReturnRepository;
import com.retail.ops.pos.repository.SaleTransactionRepository;
import com.retail.ops.pos.service.CashierShiftService;
import com.retail.ops.pos.service.PosDocumentService;
import com.retail.ops.pos.service.SaleReturnService;
import com.retail.ops.pos.service.SaleTransactionService;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.repository.StoreRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class PosDocumentServiceImpl implements PosDocumentService {

    SaleTransactionService saleTransactionService;
    SaleReturnService saleReturnService;
    CashierShiftService cashierShiftService;
    SaleTransactionRepository saleTransactionRepository;
    SaleItemRepository saleItemRepository;
    SalePaymentRepository salePaymentRepository;
    SaleReturnRepository saleReturnRepository;
    CashMovementRepository cashMovementRepository;
    StoreRepository storeRepository;
    CashMovementMapper cashMovementMapper;
    PdfRenderService pdfRenderService;
    QrCodeGenerator qrCodeGenerator;
    DocumentFormatter documentFormatter;
    PosDocumentLabels posDocumentLabels;
    DocumentProperties documentProperties;

    private static final List<SaleStatus> COUNTED_SALE_STATUSES =
            List.of(SaleStatus.COMPLETED, SaleStatus.PARTIALLY_RETURNED, SaleStatus.FULLY_RETURNED);

    @Override
    public PdfDocument generateSaleReceipt(String transactionId, PaperFormat paperFormat) {
        SaleTransactionResponseDto sale = saleTransactionService.getSaleById(transactionId);
        CashierShiftResponseDto shift = cashierShiftService.getShiftById(sale.shiftId());

        BigDecimal lineDiscountTotal = sale.items().stream()
                .map(SaleItemResponseDto::discountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal returnedQuantityTotal = sale.items().stream()
                .map(SaleItemResponseDto::returnedQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> variables = baseVariables(sale.storeId(), paperFormat);
        variables.put("sale", sale);
        variables.put("shift", shift);
        variables.put("lineDiscountTotal", lineDiscountTotal);
        variables.put("hasReturns", returnedQuantityTotal.signum() > 0);
        variables.put("qrCode", qrCodeGenerator.toDataUri(sale.receiptNumber()));
        variables.put("footer", documentProperties.getReceiptFooter());

        byte[] content = pdfRenderService.render("sale-receipt", variables, paperFormat);
        return new PdfDocument("cek-" + sale.receiptNumber() + ".pdf", content);
    }

    @Override
    public PdfDocument generateReturnSlip(String returnId, PaperFormat paperFormat) {
        SaleReturnResponseDto saleReturn = saleReturnService.getReturnById(returnId);
        SaleTransactionResponseDto originalSale = saleTransactionService.getSaleById(saleReturn.originalTransactionId());
        CashierShiftResponseDto shift = cashierShiftService.getShiftById(saleReturn.shiftId());

        Map<String, Object> variables = baseVariables(saleReturn.storeId(), paperFormat);
        variables.put("saleReturn", saleReturn);
        variables.put("originalSale", originalSale);
        variables.put("shift", shift);
        variables.put("qrCode", qrCodeGenerator.toDataUri(saleReturn.returnNumber()));

        byte[] content = pdfRenderService.render("sale-return-slip", variables, paperFormat);
        return new PdfDocument("qaytarma-" + saleReturn.returnNumber() + ".pdf", content);
    }

    @Override
    public PdfDocument generateShiftReport(String shiftId, PaperFormat paperFormat) {
        CashierShiftResponseDto shift = cashierShiftService.getShiftById(shiftId);
        boolean interim = shift.status() == ShiftStatus.OPEN;

        Map<SaleStatus, SaleStatusSummary> salesByStatus = saleTransactionRepository
                .summarizeByShiftGroupedByStatus(shiftId).stream()
                .collect(Collectors.toMap(SaleStatusSummary::status, Function.identity()));
        List<PaymentMethodSummary> payments = salePaymentRepository
                .summarizeByShiftGroupedByMethod(shiftId, SaleStatus.VOIDED);
        List<PaymentMethodSummary> refunds = saleReturnRepository.summarizeRefundsByShiftGroupedByMethod(shiftId);
        List<CashMovementResponseDto> cashMovements = cashMovementRepository.findByShiftIdOrderByCreatedAtAsc(shiftId)
                .stream()
                .map(cashMovementMapper::mapEntityToResponse)
                .toList();

        long saleCount = 0;
        BigDecimal grossSales = BigDecimal.ZERO;
        BigDecimal discounts = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        for (SaleStatus status : COUNTED_SALE_STATUSES) {
            SaleStatusSummary summary = salesByStatus.get(status);
            if (summary != null) {
                saleCount += summary.transactionCount();
                grossSales = grossSales.add(summary.grandTotal());
                discounts = discounts.add(summary.discountAmount());
                tax = tax.add(summary.taxAmount());
            }
        }
        discounts = discounts.add(saleItemRepository.sumLineDiscountsByShift(shiftId, SaleStatus.VOIDED));
        SaleStatusSummary voided = salesByStatus.get(SaleStatus.VOIDED);
        long refundCount = refunds.stream().mapToLong(PaymentMethodSummary::operationCount).sum();
        BigDecimal refundTotal = sumAmounts(refunds);

        Map<CashMovementType, BigDecimal> cashMovementTotals = new EnumMap<>(CashMovementType.class);
        for (CashMovementType type : CashMovementType.values()) {
            cashMovementTotals.put(type, BigDecimal.ZERO);
        }
        cashMovements.forEach(movement ->
                cashMovementTotals.merge(movement.movementType(), movement.amount(), BigDecimal::add));

        BigDecimal cashRefunds = refunds.stream()
                .filter(refund -> refund.paymentMethod() == PaymentMethod.CASH)
                .map(PaymentMethodSummary::amount)
                .findFirst()
                .orElse(BigDecimal.ZERO);

        Map<String, Object> variables = baseVariables(shift.storeId(), paperFormat);
        variables.put("shift", shift);
        variables.put("interim", interim);
        variables.put("saleCount", saleCount);
        variables.put("grossSales", grossSales);
        variables.put("discounts", discounts);
        variables.put("tax", tax);
        variables.put("voidedCount", voided != null ? voided.transactionCount() : 0L);
        variables.put("voidedTotal", voided != null ? voided.grandTotal() : BigDecimal.ZERO);
        variables.put("refundCount", refundCount);
        variables.put("refundTotal", refundTotal);
        variables.put("netSales", grossSales.subtract(refundTotal));
        variables.put("payments", payments);
        variables.put("paymentsTotal", sumAmounts(payments));
        variables.put("refunds", refunds);
        variables.put("cashRefunds", cashRefunds);
        variables.put("cashMovements", cashMovements);
        variables.put("floatIn", cashMovementTotals.get(CashMovementType.FLOAT_IN));
        variables.put("safeDrop", cashMovementTotals.get(CashMovementType.SAFE_DROP));
        variables.put("payOut", cashMovementTotals.get(CashMovementType.PAY_OUT));

        String prefix = interim ? "x-hesabat-" : "z-hesabat-";
        byte[] content = pdfRenderService.render("shift-report", variables, paperFormat);
        return new PdfDocument(prefix + shift.shiftNumber() + ".pdf", content);
    }

    private Map<String, Object> baseVariables(String storeId, PaperFormat paperFormat) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));
        Map<String, Object> variables = new HashMap<>();
        variables.put("store", store);
        variables.put("companyName", documentProperties.getCompanyName());
        variables.put("thermal", paperFormat.isRoll());
        variables.put("fmt", documentFormatter);
        variables.put("labels", posDocumentLabels);
        return variables;
    }

    private BigDecimal sumAmounts(List<PaymentMethodSummary> summaries) {
        return summaries.stream()
                .map(PaymentMethodSummary::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
