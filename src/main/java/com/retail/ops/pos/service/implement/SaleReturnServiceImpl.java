package com.retail.ops.pos.service.implement;

import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.service.StoreInventoryService;
import com.retail.ops.pos.dto.request.CreateSaleReturnRequestDto;
import com.retail.ops.pos.dto.request.SaleReturnItemRequestDto;
import com.retail.ops.pos.dto.response.SaleReturnResponseDto;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.entity.SaleItemEntity;
import com.retail.ops.pos.entity.SalePaymentEntity;
import com.retail.ops.pos.entity.SaleReturnEntity;
import com.retail.ops.pos.entity.SaleReturnItemEntity;
import com.retail.ops.pos.entity.SaleTransactionEntity;
import com.retail.ops.pos.mapper.SaleReturnMapper;
import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.ReturnDisposition;
import com.retail.ops.pos.model.ReturnReason;
import com.retail.ops.pos.model.SaleStatus;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashierShiftRepository;
import com.retail.ops.pos.repository.SaleItemRepository;
import com.retail.ops.pos.repository.SalePaymentRepository;
import com.retail.ops.pos.repository.SaleReturnItemRepository;
import com.retail.ops.pos.repository.SaleReturnRepository;
import com.retail.ops.pos.repository.SaleTransactionRepository;
import com.retail.ops.pos.service.SaleReturnService;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class SaleReturnServiceImpl implements SaleReturnService {

    static final Set<UnitOfMeasure> COUNTABLE_UNITS = Set.of(UnitOfMeasure.PIECE, UnitOfMeasure.PACK, UnitOfMeasure.BOX);
    static final Set<ReturnReason> NON_RESTOCKABLE_REASONS = Set.of(ReturnReason.DEFECTIVE_OR_DAMAGED, ReturnReason.EXPIRED_PRODUCT);

    SaleReturnRepository saleReturnRepository;
    SaleReturnItemRepository saleReturnItemRepository;
    SaleTransactionRepository saleTransactionRepository;
    SaleItemRepository saleItemRepository;
    SalePaymentRepository salePaymentRepository;
    CashierShiftRepository cashierShiftRepository;
    StoreRepository storeRepository;
    UserRepository userRepository;
    StoreInventoryService storeInventoryService;
    SaleReturnMapper saleReturnMapper;

    @Override
    public Page<SaleReturnResponseDto> getReturnsByStore(String storeId, Pageable pageable) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }
        return mapReturnPage(saleReturnRepository.findByStoreId(storeId, pageable));
    }

    @Override
    public Page<SaleReturnResponseDto> getReturnsByShift(String shiftId, Pageable pageable) {
        if (!cashierShiftRepository.existsById(shiftId)) {
            throw new ResourceNotFoundException("Kassa növbəsi tapılmadı");
        }
        return mapReturnPage(saleReturnRepository.findByShiftId(shiftId, pageable));
    }

    @Override
    public List<SaleReturnResponseDto> getReturnsByOriginalTransaction(String transactionId) {
        if (!saleTransactionRepository.existsById(transactionId)) {
            throw new ResourceNotFoundException("Satış əməliyyatı tapılmadı");
        }

        List<SaleReturnEntity> returns = saleReturnRepository.findAllByOriginalTransactionIdOrderByCreatedAtDesc(transactionId);
        if (returns.isEmpty()) {
            return List.of();
        }

        Map<String, List<SaleReturnItemEntity>> itemsByReturnId = groupItemsByReturnId(returns);
        return returns.stream()
                .map(saleReturn -> saleReturnMapper.mapEntityToResponse(
                        saleReturn, itemsByReturnId.getOrDefault(saleReturn.getId(), List.of())))
                .toList();
    }

    private void applyReturnStockMovements(SaleReturnEntity saleReturn, List<SaleReturnItemEntity> items) {
        List<String> priorReturnIds = saleReturnRepository
                .findAllByOriginalTransactionIdOrderByCreatedAtDesc(saleReturn.getOriginalTransaction().getId())
                .stream()
                .map(SaleReturnEntity::getId)
                .toList();
        StockMovementType writeOffType = saleReturn.getReason() == ReturnReason.EXPIRED_PRODUCT
                ? StockMovementType.EXPIRY_WRITE_OFF
                : StockMovementType.DAMAGE_WRITE_OFF;

        for (SaleReturnItemEntity item : items) {
            if (item.getDisposition() == ReturnDisposition.RESTOCKABLE) {
                storeInventoryService.restoreStock(saleReturnMapper.toRestoreRequest(saleReturn, item, priorReturnIds));
            } else {
                storeInventoryService.recordReturnWriteOff(saleReturnMapper.toWriteOffRequest(saleReturn, item, writeOffType));
            }
        }
    }

    @Override
    public SaleReturnResponseDto getReturnByNumber(String returnNumber) {
        return saleReturnRepository.findWithDetailsByReturnNumber(returnNumber.trim().toUpperCase())
                .map(this::mapWithItems)
                .orElseThrow(() -> new ResourceNotFoundException("Qaytarma aktı tapılmadı"));
    }

    @Override
    public SaleReturnResponseDto getReturnById(String returnId) {
        return saleReturnRepository.findWithDetailsById(returnId)
                .map(this::mapWithItems)
                .orElseThrow(() -> new ResourceNotFoundException("Qaytarma aktı tapılmadı"));
    }

    @Override
    @Transactional
    public SaleReturnResponseDto processReturn(CreateSaleReturnRequestDto request) {
        SaleTransactionEntity originalTransaction = findReturnableTransactionOrThrow(request.originalTransactionId());
        CashierShiftEntity shift = findOpenShiftOrThrow(request.shiftId());
        if (!shift.getStore().getId().equals(originalTransaction.getStore().getId())) {
            throw new ConflictException("Qaytarma yalnız satışın aparıldığı mağazanın növbəsində icra edilə bilər");
        }

        validateNoDuplicateSaleItems(request.items());
        request.items().forEach(item -> validateDispositionForReason(request.reason(), item.disposition()));
        validateRefundMethod(originalTransaction.getId(), request.refundMethod());

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity approver = resolveApprover(currentUser, shift);
        String actorId = currentUser != null ? currentUser.getId() : approver.getId();
        Instant now = Instant.now();

        SaleReturnEntity savedReturn = saleReturnRepository.saveAndFlush(saleReturnMapper.toNewSaleReturn(
                request, originalTransaction, shift, shift.getCashier(), approver,
                generateReturnNumber(originalTransaction.getStore().getCode()),
                trimToNull(request.notes()), now, actorId
        ));

        List<SaleItemEntity> saleItems = saleItemRepository.findAllByTransactionIdOrderByCreatedAtAsc(originalTransaction.getId());
        Map<String, SaleItemEntity> saleItemsById = saleItems.stream()
                .collect(Collectors.toMap(SaleItemEntity::getId, Function.identity()));

        List<SaleReturnItemEntity> returnItems = new ArrayList<>();
        for (SaleReturnItemRequestDto itemRequest : request.items()) {
            SaleItemEntity saleItem = saleItemsById.get(itemRequest.saleItemId());
            if (saleItem == null) {
                throw new BadRequestException("Satış sətri bu çekə aid deyil: " + itemRequest.saleItemId());
            }
            BigDecimal refundAmount = calculateRefundAmount(originalTransaction, saleItem, itemRequest.quantity());

            saleItem.setReturnedQuantity(saleItem.getReturnedQuantity().add(itemRequest.quantity()));
            saleItem.setUpdatedBy(actorId);
            returnItems.add(saleReturnMapper.toNewSaleReturnItem(
                    savedReturn, saleItem, itemRequest.quantity(), refundAmount, itemRequest.disposition(), actorId));
        }
        saleItemRepository.saveAllAndFlush(saleItems);
        List<SaleReturnItemEntity> savedItems = saleReturnItemRepository.saveAllAndFlush(returnItems);

        applyReturnStockMovements(savedReturn, savedItems);

        BigDecimal totalRefund = savedItems.stream()
                .map(SaleReturnItemEntity::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalRefund.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qaytarılacaq məbləğ sıfırdan böyük olmalıdır");
        }

        applyRefundToShift(shift, request.refundMethod(), totalRefund, actorId);
        updateOriginalTransactionStatus(originalTransaction, saleItems, actorId);

        savedReturn.setTotalRefundAmount(totalRefund);
        return saleReturnMapper.mapEntityToResponse(saleReturnRepository.saveAndFlush(savedReturn), savedItems);
    }

    private BigDecimal calculateRefundAmount(SaleTransactionEntity transaction, SaleItemEntity saleItem, BigDecimal quantity) {
        BigDecimal remainingQuantity = saleItem.getQuantity().subtract(saleItem.getReturnedQuantity());
        if (quantity.compareTo(remainingQuantity) > 0) {
            throw new ConflictException("Qaytarılan miqdar satılmış və hələ qaytarılmamış miqdarı aşır ("
                    + saleItem.getProduct().getName() + "). Qaytarıla bilən: " + remainingQuantity);
        }
        if (COUNTABLE_UNITS.contains(saleItem.getProduct().getUnitOfMeasure()) && quantity.stripTrailingZeros().scale() > 0) {
            throw new BadRequestException("Ədədlə satılan məhsulun qaytarılan miqdarı tam ədəd olmalıdır: "
                    + saleItem.getProduct().getName());
        }

        BigDecimal netLineAmount = allocateNetLineAmount(transaction, saleItem.getLineTotal());
        if (quantity.compareTo(remainingQuantity) == 0) {
            BigDecimal alreadyRefunded = saleReturnItemRepository.sumRefundAmountBySaleItemId(saleItem.getId());
            return netLineAmount.subtract(alreadyRefunded).max(BigDecimal.ZERO);
        }
        return netLineAmount.multiply(quantity).divide(saleItem.getQuantity(), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal allocateNetLineAmount(SaleTransactionEntity transaction, BigDecimal lineTotal) {
        BigDecimal subtotal = transaction.getSubtotalAmount();
        if (subtotal.compareTo(BigDecimal.ZERO) == 0 || subtotal.compareTo(transaction.getGrandTotal()) == 0) {
            return lineTotal;
        }
        return lineTotal.multiply(transaction.getGrandTotal()).divide(subtotal, 2, RoundingMode.HALF_UP);
    }

    private void applyRefundToShift(CashierShiftEntity shift, PaymentMethod refundMethod, BigDecimal totalRefund, String actorId) {
        if (refundMethod == PaymentMethod.CASH) {
            if (shift.getExpectedCash().compareTo(totalRefund) < 0) {
                throw new ConflictException("Kassada geri ödəniş üçün kifayət qədər nağd pul yoxdur. Cari balans: "
                        + shift.getExpectedCash());
            }
            shift.setExpectedCash(shift.getExpectedCash().subtract(totalRefund));
        }
        shift.setTotalRefunds(shift.getTotalRefunds().add(totalRefund));
        shift.setUpdatedBy(actorId);
        cashierShiftRepository.saveAndFlush(shift);
    }

    private void updateOriginalTransactionStatus(SaleTransactionEntity transaction, List<SaleItemEntity> saleItems, String actorId) {
        boolean fullyReturned = saleItems.stream()
                .allMatch(item -> item.getReturnedQuantity().compareTo(item.getQuantity()) >= 0);
        transaction.setStatus(fullyReturned ? SaleStatus.FULLY_RETURNED : SaleStatus.PARTIALLY_RETURNED);
        transaction.setUpdatedBy(actorId);
        saleTransactionRepository.saveAndFlush(transaction);
    }

    private void validateNoDuplicateSaleItems(List<SaleReturnItemRequestDto> items) {
        Set<String> seen = new HashSet<>();
        for (SaleReturnItemRequestDto item : items) {
            if (!seen.add(item.saleItemId())) {
                throw new BadRequestException("Qaytarmada təkrarlanan satış sətri var: " + item.saleItemId());
            }
        }
    }

    private void validateDispositionForReason(ReturnReason reason, ReturnDisposition disposition) {
        if (NON_RESTOCKABLE_REASONS.contains(reason) && disposition == ReturnDisposition.RESTOCKABLE) {
            throw new BadRequestException("Zədəli və ya müddəti bitmiş məhsul yenidən satış stokuna qaytarıla bilməz");
        }
    }

    private void validateRefundMethod(String transactionId, PaymentMethod refundMethod) {
        boolean paidWithMethod = salePaymentRepository.findAllByTransactionIdOrderByCreatedAtAsc(transactionId)
                .stream()
                .map(SalePaymentEntity::getPaymentMethod)
                .anyMatch(method -> method == refundMethod);
        if (!paidWithMethod) {
            throw new BadRequestException("Geri ödəmə yalnız orijinal çekdə istifadə olunmuş ödəniş üsulu ilə edilə bilər");
        }
    }

    private EmployeeEntity resolveApprover(UserEntity currentUser, CashierShiftEntity shift) {
        EmployeeEntity employee = currentUser != null ? currentUser.getEmployee() : null;
        if (employee == null) {
            throw new ConflictException("Qaytarmanı təsdiqləyən əməkdaş müəyyən edilə bilmədi");
        }
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new ConflictException("Passiv işçi qaytarmanı təsdiqləyə bilməz");
        }
        if (employee.getRole() != EmployeeRole.STORE_MANAGER && employee.getRole() != EmployeeRole.HQ_ADMIN) {
            throw new ConflictException("Qaytarma yalnız mağaza meneceri və ya baş ofis admini tərəfindən təsdiqlənə bilər");
        }
        if (employee.getRole() != EmployeeRole.HQ_ADMIN
                && !employee.getStore().getId().equals(shift.getStore().getId())) {
            throw new ConflictException("Başqa mağazanın meneceri bu qaytarmanı təsdiqləyə bilməz");
        }
        return employee;
    }

    private SaleTransactionEntity findReturnableTransactionOrThrow(String transactionId) {
        SaleTransactionEntity transaction = saleTransactionRepository.findWithDetailsById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Satış əməliyyatı tapılmadı"));
        if (transaction.getStatus() != SaleStatus.COMPLETED && transaction.getStatus() != SaleStatus.PARTIALLY_RETURNED) {
            throw new ConflictException("Yalnız COMPLETED və ya PARTIALLY_RETURNED statuslu çek üzrə qaytarma edilə bilər");
        }
        return transaction;
    }

    private CashierShiftEntity findOpenShiftOrThrow(String shiftId) {
        CashierShiftEntity shift = cashierShiftRepository.findWithDetailsById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Kassa növbəsi tapılmadı"));
        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Qaytarma yalnız açıq (OPEN) növbədə icra edilə bilər");
        }
        return shift;
    }

    private Page<SaleReturnResponseDto> mapReturnPage(Page<SaleReturnEntity> page) {
        if (page.isEmpty()) {
            return page.map(saleReturn -> saleReturnMapper.mapEntityToResponse(saleReturn, List.of()));
        }
        Map<String, List<SaleReturnItemEntity>> itemsByReturnId = groupItemsByReturnId(page.getContent());
        return page.map(saleReturn -> saleReturnMapper.mapEntityToResponse(
                saleReturn, itemsByReturnId.getOrDefault(saleReturn.getId(), List.of())));
    }

    private Map<String, List<SaleReturnItemEntity>> groupItemsByReturnId(List<SaleReturnEntity> returns) {
        return saleReturnItemRepository
                .findAllBySaleReturnIdInOrderByCreatedAtAsc(returns.stream().map(SaleReturnEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(item -> item.getSaleReturn().getId()));
    }

    private SaleReturnResponseDto mapWithItems(SaleReturnEntity saleReturn) {
        return saleReturnMapper.mapEntityToResponse(
                saleReturn, saleReturnItemRepository.findAllBySaleReturnIdOrderByCreatedAtAsc(saleReturn.getId()));
    }

    private String generateReturnNumber(String storeCode) {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "RET-" + storeCode + "-" + datePart + "-" + randomPart;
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
