package com.retail.ops.pos.service.implement;

import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.pos.dto.request.CloseShiftRequestDto;
import com.retail.ops.pos.dto.request.OpenShiftRequestDto;
import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.entity.CashRegisterEntity;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.mapper.CashierShiftMapper;
import com.retail.ops.pos.model.RegisterStatus;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashRegisterRepository;
import com.retail.ops.pos.repository.CashierShiftRepository;
import com.retail.ops.pos.service.CashierShiftService;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.staff.repository.EmployeeRepository;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class CashierShiftServiceImpl implements CashierShiftService {

    CashierShiftRepository cashierShiftRepository;
    CashRegisterRepository cashRegisterRepository;
    StoreRepository storeRepository;
    EmployeeRepository employeeRepository;
    UserRepository userRepository;
    CashierShiftMapper cashierShiftMapper;

    static final BigDecimal DISCREPANCY_TOLERANCE = new BigDecimal("1.00");

    @Override
    public Page<CashierShiftResponseDto> getShiftsByStore(String storeId, ShiftStatus status, Instant from,
                                                          Instant to, Pageable pageable) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Başlanğıc tarixi son tarixdən sonra ola bilməz");
        }

        return cashierShiftRepository.searchShifts(storeId, status, from, to, pageable)
                .map(cashierShiftMapper::mapEntityToResponse);
    }

    @Override
    public CashierShiftResponseDto getOpenShiftByRegister(String registerId) {
        CashierShiftEntity shift = cashierShiftRepository
                .findByRegisterIdAndStatus(registerId, ShiftStatus.OPEN)
                .orElseThrow(() -> new ResourceNotFoundException("Bu kassa üzrə açıq növbə tapılmadı"));
        return cashierShiftMapper.mapEntityToResponse(shift);
    }

    @Override
    public CashierShiftResponseDto getOpenShiftByCashier(String cashierId) {
        CashierShiftEntity shift = cashierShiftRepository
                .findByCashierIdAndStatus(cashierId, ShiftStatus.OPEN)
                .orElseThrow(() -> new ResourceNotFoundException("Bu kassir üzrə açıq növbə tapılmadı"));
        return cashierShiftMapper.mapEntityToResponse(shift);
    }

    @Override
    public CashierShiftResponseDto getShiftById(String shiftId) {
        return cashierShiftMapper.mapEntityToResponse(findShiftOrThrow(shiftId));
    }

    @Override
    @Transactional
    public CashierShiftResponseDto openShift(OpenShiftRequestDto request) {
        StoreEntity store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));

        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız aktiv mağazalarda kassa növbəsi açıla bilər");
        }

        CashRegisterEntity register = cashRegisterRepository.findById(request.registerId())
                .orElseThrow(() -> new ResourceNotFoundException("Kassa tapılmadı"));

        if (!register.getStore().getId().equals(store.getId())) {
            throw new ConflictException("Seçilmiş kassa göstərilən mağazaya aid deyil");
        }

        if (register.getStatus() != RegisterStatus.ACTIVE) {
            throw new ConflictException("Yalnız aktiv statuslu kassada növbə açıla bilər");
        }

        EmployeeEntity cashier = employeeRepository.findById(request.cashierId())
                .orElseThrow(() -> new ResourceNotFoundException("Kassir tapılmadı"));

        if (cashier.getStatus() != EmployeeStatus.ACTIVE) {
            throw new ConflictException("Yalnız aktiv işçi statusunda olan kassir növbə aça bilər");
        }

        if (!cashier.getStore().getId().equals(store.getId())) {
            throw new ConflictException("Kassir bu mağazaya təhkim olunmayıb");
        }

        if (cashierShiftRepository.existsByRegisterIdAndStatus(register.getId(), ShiftStatus.OPEN)) {
            throw new ConflictException("Bu kassada artıq açıq növbə mövcuddur");
        }

        if (cashierShiftRepository.existsByCashierIdAndStatus(cashier.getId(), ShiftStatus.OPEN)) {
            throw new ConflictException("Bu kassirin artıq aktiv açıq növbəsi mövcuddur");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity operator = currentUser != null ? currentUser.getEmployee() : null;
        if (operator != null && operator.getRole() == EmployeeRole.CASHIER
                && !operator.getId().equals(cashier.getId())) {
            throw new ConflictException("Kassir yalnız öz adına növbə aça bilər");
        }

        CashierShiftEntity shift = cashierShiftMapper.mapCreateRequestToEntity(request);
        shift.setStore(store);
        shift.setRegister(register);
        shift.setCashier(cashier);
        shift.setShiftNumber(generateShiftNumber(register.getRegisterCode()));
        shift.setStatus(ShiftStatus.OPEN);
        shift.setOpenedAt(Instant.now());
        shift.setExpectedCash(request.openingFloat());
        shift.setTotalCashSales(BigDecimal.ZERO);
        shift.setTotalCardSales(BigDecimal.ZERO);
        shift.setTotalOtherSales(BigDecimal.ZERO);
        shift.setTotalRefunds(BigDecimal.ZERO);
        shift.setNotes(trimToNull(request.notes()));
        shift.setCreatedBy(currentUser != null ? currentUser.getId() : cashier.getId());

        return cashierShiftMapper.mapEntityToResponse(cashierShiftRepository.save(shift));
    }

    @Override
    @Transactional
    public CashierShiftResponseDto closeShift(String shiftId, CloseShiftRequestDto request) {
        CashierShiftEntity shift = findShiftOrThrow(shiftId);

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Yalnız açıq (OPEN) statuslu növbə bağlana bilər");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity closedBy = currentUser != null ? currentUser.getEmployee() : null;

        if (closedBy != null && closedBy.getRole() != EmployeeRole.HQ_ADMIN
                && !closedBy.getStore().getId().equals(shift.getStore().getId())) {
            throw new ConflictException("Başqa mağazanın əməkdaşı bu növbəni bağlaya bilməz");
        }

        if (closedBy != null && closedBy.getRole() == EmployeeRole.CASHIER
                && !closedBy.getId().equals(shift.getCashier().getId())) {
            throw new ConflictException("Kassir yalnız öz növbəsini bağlaya bilər");
        }

        BigDecimal countedCash = request.countedCash();
        BigDecimal variance = countedCash.subtract(shift.getExpectedCash());
        ShiftStatus targetStatus = variance.abs().compareTo(DISCREPANCY_TOLERANCE) > 0
                ? ShiftStatus.DISCREPANCY_REVIEW
                : ShiftStatus.CLOSED;

        shift.setCountedCash(countedCash);
        shift.setCashVariance(variance);
        shift.setStatus(targetStatus);
        shift.setClosedAt(Instant.now());
        shift.setClosedBy(closedBy != null ? closedBy : shift.getCashier());
        shift.setNotes(mergeNotes(shift.getNotes(), request.notes()));
        shift.setUpdatedBy(currentUser != null ? currentUser.getId() : shift.getCashier().getId());

        return cashierShiftMapper.mapEntityToResponse(cashierShiftRepository.save(shift));
    }

    @Override
    @Transactional
    public CashierShiftResponseDto approveShiftDiscrepancy(String shiftId, String resolutionNotes) {
        CashierShiftEntity shift = findShiftOrThrow(shiftId);

        if (shift.getStatus() != ShiftStatus.DISCREPANCY_REVIEW) {
            throw new ConflictException("Yalnız fərq araşdırmasında olan növbə təsdiqlənə bilər");
        }

        if (resolutionNotes == null || resolutionNotes.isBlank()) {
            throw new BadRequestException("Kassa fərqinin təsdiqi üçün izahat qeydi mütləqdir");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity approver = currentUser != null ? currentUser.getEmployee() : null;

        if (approver != null && approver.getRole() != EmployeeRole.HQ_ADMIN
                && !approver.getStore().getId().equals(shift.getStore().getId())) {
            throw new ConflictException("Başqa mağazanın meneceri bu növbə fərqini təsdiqləyə bilməz");
        }

        String auditNote = "[Fərq təsdiqləndi: " + shift.getCashVariance() + " AZN] " + resolutionNotes.trim();
        shift.setStatus(ShiftStatus.CLOSED);
        shift.setNotes(mergeNotes(shift.getNotes(), auditNote));
        shift.setUpdatedBy(currentUser != null ? currentUser.getId() : shift.getCashier().getId());

        return cashierShiftMapper.mapEntityToResponse(cashierShiftRepository.save(shift));
    }

    private CashierShiftEntity findShiftOrThrow(String shiftId) {
        return cashierShiftRepository.findWithDetailsById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Kassa növbəsi tapılmadı"));
    }

    private String generateShiftNumber(String registerCode) {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codePart = registerCode.length() > 12 ? registerCode.substring(0, 12) : registerCode;
        return "SHF-" + codePart + "-" + datePart + "-" + randomPart;
    }

    private String mergeNotes(String existingNotes, String newNotes) {
        String trimmedNew = trimToNull(newNotes);
        if (trimmedNew == null) {
            return existingNotes;
        }
        if (existingNotes == null || existingNotes.isBlank()) {
            return trimmedNew;
        }
        String combined = existingNotes + " | " + trimmedNew;
        return combined.length() > 500 ? combined.substring(0, 500) : combined;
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
