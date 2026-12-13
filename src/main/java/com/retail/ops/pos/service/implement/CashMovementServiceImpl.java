package com.retail.ops.pos.service.implement;

import com.retail.ops.auth.entity.UserEntity;
import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.pos.dto.request.CreateCashMovementRequestDto;
import com.retail.ops.pos.dto.response.CashMovementResponseDto;
import com.retail.ops.pos.entity.CashMovementEntity;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.pos.mapper.CashMovementMapper;
import com.retail.ops.pos.model.CashMovementType;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashMovementRepository;
import com.retail.ops.pos.repository.CashierShiftRepository;
import com.retail.ops.pos.service.CashMovementService;
import com.retail.ops.staff.entity.EmployeeEntity;
import com.retail.ops.staff.model.EmployeeRole;
import com.retail.ops.staff.model.EmployeeStatus;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class CashMovementServiceImpl implements CashMovementService {

    CashMovementRepository cashMovementRepository;
    CashierShiftRepository cashierShiftRepository;
    UserRepository userRepository;
    CashMovementMapper cashMovementMapper;

    @Override
    public Page<CashMovementResponseDto> getMovementsByShift(String shiftId, Pageable pageable) {
        if (!cashierShiftRepository.existsById(shiftId)) {
            throw new ResourceNotFoundException("Kassa növbəsi tapılmadı");
        }
        return cashMovementRepository.findByShiftId(shiftId, pageable)
                .map(cashMovementMapper::mapEntityToResponse);
    }

    @Override
    @Transactional
    public CashMovementResponseDto createMovement(CreateCashMovementRequestDto request) {
        CashierShiftEntity shift = cashierShiftRepository.findWithDetailsById(request.shiftId())
                .orElseThrow(() -> new ResourceNotFoundException("Kassa növbəsi tapılmadı"));

        if (shift.getStatus() != ShiftStatus.OPEN) {
            throw new ConflictException("Nağd pul hərəkəti yalnız açıq növbədə icra edilə bilər");
        }

        UserEntity currentUser = resolveCurrentUser();
        EmployeeEntity performer = resolvePerformer(currentUser, shift);
        EmployeeEntity approver = resolveApprover(request.movementType(), performer);

        if (request.movementType() == CashMovementType.FLOAT_IN) {
            shift.setExpectedCash(shift.getExpectedCash().add(request.amount()));
        } else {
            if (shift.getExpectedCash().compareTo(request.amount()) < 0) {
                throw new ConflictException("Kassada kifayət qədər gözlənilən nağd pul yoxdur. Cari balans: "
                        + shift.getExpectedCash());
            }
            shift.setExpectedCash(shift.getExpectedCash().subtract(request.amount()));
        }

        String actorId = currentUser != null ? currentUser.getId() : performer.getId();
        shift.setUpdatedBy(actorId);
        cashierShiftRepository.saveAndFlush(shift);

        CashMovementEntity movement = cashMovementMapper.mapCreateRequestToEntity(request);
        movement.setShift(shift);
        movement.setPerformedBy(performer);
        movement.setApprovedBy(approver);
        movement.setReason(request.reason().trim());
        movement.setCreatedBy(actorId);

        return cashMovementMapper.mapEntityToResponse(cashMovementRepository.save(movement));
    }

    private EmployeeEntity resolvePerformer(UserEntity currentUser, CashierShiftEntity shift) {
        if (currentUser != null && currentUser.getEmployee() != null) {
            EmployeeEntity employee = currentUser.getEmployee();
            if (employee.getStatus() != EmployeeStatus.ACTIVE) {
                throw new ConflictException("Passiv işçi kassa əməliyyatı apara bilməz");
            }
            if (employee.getRole() != EmployeeRole.HQ_ADMIN
                    && !employee.getStore().getId().equals(shift.getStore().getId())) {
                throw new ConflictException("İşçi bu mağazaya aid deyil");
            }
            if (employee.getRole() == EmployeeRole.CASHIER && !employee.getId().equals(shift.getCashier().getId())) {
                throw new ConflictException("Kassir yalnız öz növbəsində nağd pul hərəkəti apara bilər");
            }
            return employee;
        }
        return shift.getCashier();
    }

    private EmployeeEntity resolveApprover(CashMovementType movementType, EmployeeEntity performer) {
        boolean isManager = performer.getRole() == EmployeeRole.STORE_MANAGER
                || performer.getRole() == EmployeeRole.HQ_ADMIN;
        if (movementType == CashMovementType.PAY_OUT && !isManager) {
            throw new ConflictException("Kassadan məxaric (PAY_OUT) yalnız mağaza meneceri tərəfindən icra edilə bilər");
        }
        if ((movementType == CashMovementType.SAFE_DROP || movementType == CashMovementType.PAY_OUT) && isManager) {
            return performer;
        }
        return null;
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
