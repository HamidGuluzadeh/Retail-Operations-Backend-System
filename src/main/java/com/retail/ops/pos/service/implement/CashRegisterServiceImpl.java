package com.retail.ops.pos.service.implement;

import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.pos.dto.request.CreateCashRegisterRequestDto;
import com.retail.ops.pos.dto.request.UpdateCashRegisterRequestDto;
import com.retail.ops.pos.dto.response.CashRegisterResponseDto;
import com.retail.ops.pos.entity.CashRegisterEntity;
import com.retail.ops.pos.mapper.CashRegisterMapper;
import com.retail.ops.pos.model.RegisterStatus;
import com.retail.ops.pos.model.ShiftStatus;
import com.retail.ops.pos.repository.CashRegisterRepository;
import com.retail.ops.pos.repository.CashierShiftRepository;
import com.retail.ops.pos.service.CashRegisterService;
import com.retail.ops.staff.entity.StoreEntity;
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

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class CashRegisterServiceImpl implements CashRegisterService {
    CashRegisterRepository cashRegisterRepository;
    CashierShiftRepository cashierShiftRepository;
    StoreRepository storeRepository;
    CashRegisterMapper cashRegisterMapper;

    @Override
    public Page<CashRegisterResponseDto> getRegistersByStore(String storeId, Pageable pageable) {
        ensureStoreExists(storeId);
        return cashRegisterRepository.findByStoreId(storeId, pageable)
                .map(cashRegisterMapper::mapEntityToResponse);
    }

    @Override
    public List<CashRegisterResponseDto> getActiveRegistersByStore(String storeId) {
        ensureStoreExists(storeId);
        return cashRegisterRepository.findByStoreIdAndStatus(storeId, RegisterStatus.ACTIVE)
                .stream()
                .map(cashRegisterMapper::mapEntityToResponse)
                .toList();
    }

    @Override
    public CashRegisterResponseDto getRegisterByStoreAndCode(String storeId, String registerCode) {
        String normalizedCode = normalizeCode(registerCode);
        CashRegisterEntity register = cashRegisterRepository
                .findByStoreIdAndRegisterCode(storeId, normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bu mağazada göstərilən kodla kassa tapılmadı"));
        return cashRegisterMapper.mapEntityToResponse(register);
    }

    @Override
    public CashRegisterResponseDto getRegisterById(String registerId) {
        return cashRegisterMapper.mapEntityToResponse(findRegisterOrThrow(registerId));
    }

    @Override
    @Transactional
    public CashRegisterResponseDto createRegister(CreateCashRegisterRequestDto request) {
        StoreEntity store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));

        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız aktiv mağazalarda yeni kassa yaradıla bilər");
        }

        String normalizedCode = normalizeCode(request.registerCode());
        if (cashRegisterRepository.existsByStoreIdAndRegisterCode(store.getId(), normalizedCode)) {
            throw new ConflictException("Bu mağazada artıq eyni kodlu kassa mövcuddur");
        }

        CashRegisterEntity register = cashRegisterMapper.mapCreateRequestToEntity(request);
        register.setStore(store);
        register.setRegisterCode(normalizedCode);
        register.setName(request.name().trim());
        register.setFiscalSerialNumber(trimToNull(request.fiscalSerialNumber()));
        register.setStatus(RegisterStatus.ACTIVE);
        register.setCreatedBy(resolveCurrentUserId());

        return cashRegisterMapper.mapEntityToResponse(cashRegisterRepository.save(register));
    }

    @Override
    @Transactional
    public CashRegisterResponseDto updateRegister(String registerId, UpdateCashRegisterRequestDto request) {
        CashRegisterEntity register = findRegisterOrThrow(registerId);
        String normalizedCode = normalizeCode(request.registerCode());

        if (cashRegisterRepository.existsByStoreIdAndRegisterCodeAndIdNot(
                register.getStore().getId(), normalizedCode, registerId)) {
            throw new ConflictException("Bu mağazada artıq eyni kodlu digər kassa mövcuddur");
        }

        if (request.status() != RegisterStatus.ACTIVE) {
            ensureNoOpenShift(registerId);
        }

        cashRegisterMapper.mapUpdateRequestToEntity(request, register);
        register.setRegisterCode(normalizedCode);
        register.setName(request.name().trim());
        register.setFiscalSerialNumber(trimToNull(request.fiscalSerialNumber()));
        register.setUpdatedBy(resolveCurrentUserId());

        return cashRegisterMapper.mapEntityToResponse(cashRegisterRepository.save(register));
    }

    @Override
    @Transactional
    public CashRegisterResponseDto changeStatus(String registerId, RegisterStatus status) {
        if (status == null) {
            throw new BadRequestException("Kassa statusu boş ola bilməz");
        }
        CashRegisterEntity register = findRegisterOrThrow(registerId);

        if (register.getStatus() == status) {
            return cashRegisterMapper.mapEntityToResponse(register);
        }

        if (status != RegisterStatus.ACTIVE) {
            ensureNoOpenShift(registerId);
        }

        register.setStatus(status);
        register.setUpdatedBy(resolveCurrentUserId());

        return cashRegisterMapper.mapEntityToResponse(cashRegisterRepository.save(register));
    }

    private CashRegisterEntity findRegisterOrThrow(String registerId) {
        return cashRegisterRepository.findWithStoreById(registerId)
                .orElseThrow(() -> new ResourceNotFoundException("Kassa tapılmadı"));
    }

    private void ensureStoreExists(String storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }
    }

    private void ensureNoOpenShift(String registerId) {
        if (cashierShiftRepository.existsByRegisterIdAndStatus(registerId, ShiftStatus.OPEN)) {
            throw new ConflictException("Aktiv açıq növbəsi olan kassanın statusu dəyişdirilə bilməz");
        }
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String resolveCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "SYSTEM";
        }
        String name = authentication.getName();
        return name.length() <= 36 ? name : name.substring(0, 36);
    }
}
