package com.retail.ops.pos.service.implement;

import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.entity.StoreProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.catalog.repository.ProductBarcodeRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.entity.StoreInventoryEntity;
import com.retail.ops.inventory.repository.StoreInventoryRepository;
import com.retail.ops.inventory.service.StoreInventoryService;
import com.retail.ops.pos.dto.request.CreateSaleRequestDto;
import com.retail.ops.pos.dto.request.SaleItemRequestDto;
import com.retail.ops.pos.dto.request.SalePaymentRequestDto;
import com.retail.ops.pos.dto.request.VoidSaleRequestDto;
import com.retail.ops.pos.dto.response.SaleTransactionResponseDto;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.entity.SaleItemEntity;
import com.retail.ops.pos.entity.SalePaymentEntity;
import com.retail.ops.pos.entity.SaleTransactionEntity;
import com.retail.ops.pos.mapper.SaleTransactionMapper;
import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.SaleStatus;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashierShiftRepository;
import com.retail.ops.pos.repository.SaleItemRepository;
import com.retail.ops.pos.repository.SalePaymentRepository;
import com.retail.ops.pos.repository.SaleReturnRepository;
import com.retail.ops.pos.repository.SaleTransactionRepository;
import com.retail.ops.pos.service.SaleTransactionService;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.staff.repository.StoreRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class SaleTransactionServiceImpl implements SaleTransactionService {

    static final BigDecimal MAX_RECEIPT_AMOUNT = new BigDecimal("99999999.99");
    static final Set<UnitOfMeasure> COUNTABLE_UNITS = Set.of(UnitOfMeasure.PIECE, UnitOfMeasure.PACK, UnitOfMeasure.BOX);

    SaleTransactionRepository saleTransactionRepository;
    SaleItemRepository saleItemRepository;
    SalePaymentRepository salePaymentRepository;
    SaleReturnRepository saleReturnRepository;
    CashierShiftRepository cashierShiftRepository;
    StoreRepository storeRepository;
    UserRepository userRepository;
    StoreProductRepository storeProductRepository;
    ProductBarcodeRepository productBarcodeRepository;
    StoreInventoryRepository storeInventoryRepository;
    StoreInventoryService storeInventoryService;
    SaleTransactionMapper saleTransactionMapper;

    private record PricedLine(StoreProductEntity storeProduct,
                              String scannedBarcode,
                              BigDecimal quantity,
                              BigDecimal unitPrice,
                              BigDecimal unitCostSnapshot,
                              BigDecimal discountAmount,
                              BigDecimal taxRate,
                              BigDecimal lineTotal) {
    }

    private record PaymentLine(SalePaymentRequestDto request,
                               BigDecimal tenderedAmount,
                               BigDecimal changeAmount) {
    }

    @Override
    public Page<SaleTransactionResponseDto> getSalesByStore(String storeId,
                                                            SaleStatus status,
                                                            Instant from,
                                                            Instant to,
                                                            Pageable pageable) {
        ensureStoreExists(storeId);
        validateDateRange(from, to);
        return mapTransactionPage(saleTransactionRepository.searchSales(storeId, status, from, to, pageable));
    }

    @Override
    public Page<SaleTransactionResponseDto> getSalesByShift(String shiftId, Pageable pageable) {
        if (!cashierShiftRepository.existsById(shiftId)) {
            throw new ResourceNotFoundException("Kassa növbəsi tapılmadı");
        }
        return mapTransactionPage(saleTransactionRepository.findByShiftId(shiftId, pageable));
    }

    @Override
    public SaleTransactionResponseDto getSaleByReceiptNumber(String receiptNumber) {
        return saleTransactionRepository.findWithDetailsByReceiptNumber(receiptNumber.trim().toUpperCase())
                .map(this::mapWithDetails)
                .orElseThrow(() -> new ResourceNotFoundException("Çek tapılmadı"));
    }

    @Override
    public SaleTransactionResponseDto getSaleById(String transactionId) {
        return mapWithDetails(findTransactionOrThrow(transactionId));
    }

    @Override
    @Transactional
    public SaleTransactionResponseDto createSale(CreateSaleRequestDto request) {
        StoreEntity store = findActiveStoreOrThrow(request.storeId());
        CashierShiftEntity shift = findOpenShiftOrThrow(request.shiftId());
        if (!shift.getStore().getId().equals(store.getId())) {
            throw new ConflictException("Növbə göstərilən mağazaya aid deyil");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity operator = resolveOperator(currentUser, shift);
        String actorId = currentUser != null ? currentUser.getId() : operator.getId();

        List<PricedLine> lines = request.items().stream()
                .map(itemRequest -> priceLine(store.getId(), itemRequest))
                .toList();

        BigDecimal subtotal = lines.stream().map(PricedLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal receiptDiscount = defaultZero(request.discountAmount());
        if (receiptDiscount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Çek üzrə ümumi endirim ara cəmdən böyük ola bilməz");
        }
        BigDecimal grandTotal = subtotal.subtract(receiptDiscount);
        if (grandTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Çekin yekun məbləği sıfırdan böyük olmalıdır");
        }
        if (grandTotal.compareTo(MAX_RECEIPT_AMOUNT) > 0) {
            throw new BadRequestException("Çekin yekun məbləği icazə verilən maksimum həddi aşır");
        }

        List<PaymentLine> paymentLines = validatePayments(request.payments(), grandTotal);
        Instant now = Instant.now();

        SaleTransactionEntity transaction = saleTransactionMapper.mapCreateRequestToEntity(request);
        transaction.setReceiptNumber(generateReceiptNumber(store.getCode()));
        transaction.setStore(store);
        transaction.setShift(shift);
        transaction.setCashier(operator);
        transaction.setStatus(SaleStatus.COMPLETED);
        transaction.setSubtotalAmount(subtotal);
        transaction.setDiscountAmount(receiptDiscount);
        transaction.setTaxAmount(calculateReceiptTax(lines, subtotal, grandTotal));
        transaction.setGrandTotal(grandTotal);
        transaction.setFiscalReceiptId(trimToNull(request.fiscalReceiptId()));
        transaction.setTransactedAt(now);
        transaction.setCreatedBy(actorId);
        SaleTransactionEntity savedTransaction = saleTransactionRepository.saveAndFlush(transaction);

        List<SaleItemEntity> savedItems = saleItemRepository.saveAllAndFlush(lines.stream()
                .map(line -> saleTransactionMapper.toNewSaleItem(
                        savedTransaction, line.storeProduct(), line.scannedBarcode(), line.quantity(),
                        line.unitPrice(), line.unitCostSnapshot(), line.discountAmount(), line.taxRate(),
                        line.lineTotal(), actorId))
                .toList());

        savedItems.forEach(item -> storeInventoryService.deductStock(
                saleTransactionMapper.toSaleDeductStockRequest(savedTransaction, item)));

        List<SalePaymentEntity> savedPayments = salePaymentRepository.saveAllAndFlush(paymentLines.stream()
                .map(payment -> saleTransactionMapper.toNewSalePayment(
                        savedTransaction, payment.request(), payment.tenderedAmount(), payment.changeAmount(),
                        trimToNull(payment.request().externalReference()), now, actorId))
                .toList());

        applyPaymentsToShift(shift, savedPayments, true, actorId);

        return saleTransactionMapper.mapEntityToResponse(savedTransaction, savedItems, savedPayments);
    }

    @Override
    @Transactional
    public SaleTransactionResponseDto voidSale(String transactionId, VoidSaleRequestDto request) {
        SaleTransactionEntity transaction = findTransactionOrThrow(transactionId);
        if (transaction.getStatus() != SaleStatus.COMPLETED) {
            throw new ConflictException("Yalnız tamamlanmış (COMPLETED) çek ləğv edilə bilər");
        }
        if (saleReturnRepository.existsByOriginalTransactionId(transactionId)) {
            throw new ConflictException("Üzərində geri qaytarma aktı olan çek ləğv edilə bilməz");
        }

        CashierShiftEntity shift = findShiftOrThrow(transaction.getShift().getId());
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Bağlanmış növbəyə aid çek ləğv edilə bilməz, geri qaytarma əməliyyatı icra edin");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity voidedBy = resolveOperator(currentUser, shift);
        String actorId = currentUser != null ? currentUser.getId() : voidedBy.getId();

        List<SaleItemEntity> items = saleItemRepository.findAllByTransactionIdOrderByCreatedAtAsc(transactionId);
        List<SalePaymentEntity> payments = salePaymentRepository.findAllByTransactionIdOrderByCreatedAtAsc(transactionId);

        items.forEach(item -> storeInventoryService.restoreStock(
                saleTransactionMapper.toVoidRestoreRequest(transaction, item)));
        applyPaymentsToShift(shift, payments, false, actorId);

        transaction.setStatus(SaleStatus.VOIDED);
        transaction.setVoidReason(request.reason().trim());
        transaction.setVoidedBy(voidedBy);
        transaction.setUpdatedBy(actorId);

        return saleTransactionMapper.mapEntityToResponse(saleTransactionRepository.saveAndFlush(transaction), items, payments);
    }

    private PricedLine priceLine(String storeId, SaleItemRequestDto itemRequest) {
        StoreProductEntity storeProduct = resolveStoreProduct(storeId, itemRequest);
        ProductEntity product = storeProduct.getProduct();
        validateSellable(storeProduct, product);
        validateQuantityForUnit(product, itemRequest.quantity());

        BigDecimal unitPrice = storeProduct.getSellingPrice();
        BigDecimal lineGross = unitPrice.multiply(itemRequest.quantity()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineDiscount = defaultZero(itemRequest.discountAmount());
        if (lineDiscount.compareTo(lineGross) > 0) {
            throw new BadRequestException("Sətir endirimi məhsulun ümumi məbləğindən böyük ola bilməz: " + product.getName());
        }

        return new PricedLine(
                storeProduct,
                trimToNull(itemRequest.barcode()),
                itemRequest.quantity(),
                unitPrice,
                resolveUnitCostSnapshot(storeId, product),
                lineDiscount,
                defaultZero(product.getVatRate()),
                lineGross.subtract(lineDiscount)
        );
    }

    private StoreProductEntity resolveStoreProduct(String storeId, SaleItemRequestDto itemRequest) {
        String storeProductId = trimToNull(itemRequest.storeProductId());
        String barcode = trimToNull(itemRequest.barcode());

        if (storeProductId != null) {
            StoreProductEntity storeProduct = storeProductRepository.findWithDetailsById(storeProductId)
                    .orElseThrow(() -> new ResourceNotFoundException("Mağaza məhsulu tapılmadı"));
            if (!storeProduct.getStore().getId().equals(storeId)) {
                throw new BadRequestException("Məhsul bu mağazanın çeşidinə aid deyil");
            }
            return storeProduct;
        }

        if (barcode != null) {
            ProductBarcodeEntity productBarcode = productBarcodeRepository.findByBarcode(barcode)
                    .orElseThrow(() -> new ResourceNotFoundException("Barkod tapılmadı: " + barcode));
            return storeProductRepository.findByStoreIdAndProductId(storeId, productBarcode.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Məhsul bu mağazanın çeşidində tapılmadı"));
        }

        throw new BadRequestException("Hər satış sətri üçün storeProductId və ya barcode göndərilməlidir");
    }

    private void validateSellable(StoreProductEntity storeProduct, ProductEntity product) {
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ConflictException("Məhsul satış üçün aktiv deyil: " + product.getName());
        }
        if (storeProduct.getStatus() == StoreProductStatus.OUT_OF_STOCK) {
            throw new ConflictException("Məhsul mağazada stokda yoxdur: " + product.getName());
        }
        if (storeProduct.getStatus() != StoreProductStatus.ACTIVE) {
            throw new ConflictException("Məhsul bu mağazanın satış çeşidindən çıxarılıb: " + product.getName());
        }
    }

    private void validateQuantityForUnit(ProductEntity product, BigDecimal quantity) {
        if (COUNTABLE_UNITS.contains(product.getUnitOfMeasure()) && quantity.stripTrailingZeros().scale() > 0) {
            throw new BadRequestException("Ədədlə satılan məhsulun miqdarı tam ədəd olmalıdır: " + product.getName());
        }
    }

    private BigDecimal resolveUnitCostSnapshot(String storeId, ProductEntity product) {
        return storeInventoryRepository.findByStoreIdAndProductId(storeId, product.getId())
                .map(StoreInventoryEntity::getAverageCost)
                .filter(cost -> cost.compareTo(BigDecimal.ZERO) > 0)
                .orElse(product.getCostPrice());
    }

    private BigDecimal calculateReceiptTax(List<PricedLine> lines, BigDecimal subtotal, BigDecimal grandTotal) {
        return lines.stream()
                .map(line -> calculateIncludedTax(allocateNetAmount(line.lineTotal(), subtotal, grandTotal), line.taxRate()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal allocateNetAmount(BigDecimal lineTotal, BigDecimal subtotal, BigDecimal grandTotal) {
        if (subtotal.compareTo(grandTotal) == 0 || subtotal.compareTo(BigDecimal.ZERO) == 0) {
            return lineTotal;
        }
        return lineTotal.multiply(grandTotal).divide(subtotal, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateIncludedTax(BigDecimal grossInclusiveAmount, BigDecimal taxRate) {
        if (taxRate.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal divisor = BigDecimal.valueOf(100).add(taxRate);
        return grossInclusiveAmount.multiply(taxRate).divide(divisor, 2, RoundingMode.HALF_UP);
    }

    private List<PaymentLine> validatePayments(List<SalePaymentRequestDto> paymentRequests, BigDecimal grandTotal) {
        List<PaymentLine> result = new ArrayList<>();
        BigDecimal totalPaid = BigDecimal.ZERO;

        for (SalePaymentRequestDto payment : paymentRequests) {
            BigDecimal amount = payment.amount();
            if (payment.paymentMethod() == PaymentMethod.CASH) {
                if (payment.tenderedAmount() == null) {
                    throw new BadRequestException("Nağd ödəniş zamanı təqdim olunan məbləğ mütləqdir");
                }
                if (payment.tenderedAmount().compareTo(amount) < 0) {
                    throw new BadRequestException("Təqdim olunan nağd pul ödəniş məbləğindən az ola bilməz");
                }
                result.add(new PaymentLine(payment, payment.tenderedAmount(), payment.tenderedAmount().subtract(amount)));
            } else {
                result.add(new PaymentLine(payment, amount, BigDecimal.ZERO));
            }
            totalPaid = totalPaid.add(amount);
        }

        if (totalPaid.compareTo(grandTotal) != 0) {
            throw new BadRequestException("Ödənişlərin ümumi cəmi (" + totalPaid
                    + ") çekin yekun məbləğinə (" + grandTotal + ") bərabər olmalıdır");
        }
        return result;
    }

    private void applyPaymentsToShift(CashierShiftEntity shift,
                                      List<SalePaymentEntity> payments,
                                      boolean isAddition,
                                      String actorId) {
        BigDecimal cashDelta = sumByMethod(payments, PaymentMethod.CASH);
        BigDecimal cardDelta = sumByMethod(payments, PaymentMethod.CARD);
        BigDecimal otherDelta = payments.stream()
                .filter(payment -> payment.getPaymentMethod() != PaymentMethod.CASH
                        && payment.getPaymentMethod() != PaymentMethod.CARD)
                .map(SalePaymentEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (isAddition) {
            shift.setTotalCashSales(shift.getTotalCashSales().add(cashDelta));
            shift.setExpectedCash(shift.getExpectedCash().add(cashDelta));
            shift.setTotalCardSales(shift.getTotalCardSales().add(cardDelta));
            shift.setTotalOtherSales(shift.getTotalOtherSales().add(otherDelta));
        } else {
            if (shift.getExpectedCash().compareTo(cashDelta) < 0) {
                throw new ConflictException("Kassada çekin ləğvi üçün kifayət qədər nağd pul yoxdur. Cari balans: "
                        + shift.getExpectedCash());
            }
            shift.setTotalCashSales(shift.getTotalCashSales().subtract(cashDelta));
            shift.setExpectedCash(shift.getExpectedCash().subtract(cashDelta));
            shift.setTotalCardSales(shift.getTotalCardSales().subtract(cardDelta));
            shift.setTotalOtherSales(shift.getTotalOtherSales().subtract(otherDelta));
        }

        shift.setUpdatedBy(actorId);
        cashierShiftRepository.saveAndFlush(shift);
    }

    private BigDecimal sumByMethod(List<SalePaymentEntity> payments, PaymentMethod method) {
        return payments.stream()
                .filter(payment -> payment.getPaymentMethod() == method)
                .map(SalePaymentEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private EmployeeEntity resolveOperator(UserEntity currentUser, CashierShiftEntity shift) {
        EmployeeEntity employee = currentUser != null ? currentUser.getEmployee() : null;
        if (employee == null) {
            return shift.getCashier();
        }
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new ConflictException("Passiv işçi kassa əməliyyatı apara bilməz");
        }
        if (employee.getRole() != EmployeeRole.HQ_ADMIN
                && !employee.getStore().getId().equals(shift.getStore().getId())) {
            throw new ConflictException("İşçi bu mağazaya aid deyil");
        }
        if (employee.getRole() == EmployeeRole.CASHIER && !employee.getId().equals(shift.getCashier().getId())) {
            throw new ConflictException("Kassir yalnız öz açıq növbəsində əməliyyat apara bilər");
        }
        return employee;
    }

    private StoreEntity findActiveStoreOrThrow(String storeId) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız ACTIVE statuslu mağazada satış əməliyyatı aparıla bilər");
        }
        return store;
    }

    private CashierShiftEntity findShiftOrThrow(String shiftId) {
        return cashierShiftRepository.findWithDetailsById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Kassa növbəsi tapılmadı"));
    }

    private CashierShiftEntity findOpenShiftOrThrow(String shiftId) {
        CashierShiftEntity shift = findShiftOrThrow(shiftId);
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Satış yalnız açıq (OPEN) növbədə icra edilə bilər");
        }
        return shift;
    }

    private SaleTransactionEntity findTransactionOrThrow(String transactionId) {
        return saleTransactionRepository.findWithDetailsById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Satış əməliyyatı tapılmadı"));
    }

    private void ensureStoreExists(String storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }
    }

    private void validateDateRange(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Başlanğıc tarixi son tarixdən sonra ola bilməz");
        }
    }

    private Page<SaleTransactionResponseDto> mapTransactionPage(Page<SaleTransactionEntity> page) {
        if (page.isEmpty()) {
            return page.map(tx -> saleTransactionMapper.mapEntityToResponse(tx, List.of(), List.of()));
        }

        List<String> transactionIds = page.getContent().stream().map(SaleTransactionEntity::getId).toList();
        Map<String, List<SaleItemEntity>> itemsByTransaction = saleItemRepository
                .findAllByTransactionIdInOrderByCreatedAtAsc(transactionIds)
                .stream()
                .collect(Collectors.groupingBy(item -> item.getTransaction().getId()));
        Map<String, List<SalePaymentEntity>> paymentsByTransaction = salePaymentRepository
                .findAllByTransactionIdInOrderByCreatedAtAsc(transactionIds)
                .stream()
                .collect(Collectors.groupingBy(payment -> payment.getTransaction().getId()));

        return page.map(tx -> saleTransactionMapper.mapEntityToResponse(
                tx,
                itemsByTransaction.getOrDefault(tx.getId(), List.of()),
                paymentsByTransaction.getOrDefault(tx.getId(), List.of())
        ));
    }

    private SaleTransactionResponseDto mapWithDetails(SaleTransactionEntity transaction) {
        return saleTransactionMapper.mapEntityToResponse(
                transaction,
                saleItemRepository.findAllByTransactionIdOrderByCreatedAtAsc(transaction.getId()),
                salePaymentRepository.findAllByTransactionIdOrderByCreatedAtAsc(transaction.getId())
        );
    }

    private String generateReceiptNumber(String storeCode) {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "RCP-" + storeCode + "-" + datePart + "-" + randomPart;
    }

    private BigDecimal defaultZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private UserEntity resolveCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return userRepository.findWithEmployeeById(authentication.getName()).orElse(null);
    }

}
