package com.retail.ops.supply.service.implement;

import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceAlreadyExistsException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.supply.dto.request.CreateSupplierRequestDto;
import com.retail.ops.supply.dto.request.UpdateSupplierRequestDto;
import com.retail.ops.supply.dto.response.SupplierResponseDto;
import com.retail.ops.supply.entity.SupplierEntity;
import com.retail.ops.supply.mapper.SupplierMapper;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import com.retail.ops.supply.model.SupplierStatus;
import com.retail.ops.supply.repository.PurchaseOrderRepository;
import com.retail.ops.supply.repository.SupplierRepository;
import com.retail.ops.supply.service.SupplierService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class SupplierServiceImpl implements SupplierService {
    SupplierRepository supplierRepository;
    PurchaseOrderRepository purchaseOrderRepository;
    SupplierMapper supplierMapper;

    @Override
    public Page<SupplierResponseDto> getSuppliers(SupplierStatus status, String keyword, Pageable pageable) {
        return supplierRepository.searchSuppliers(status, normalizeSearchPattern(keyword), pageable)
                .map(supplierMapper::mapEntityToResponse);
    }

    @Override
    public SupplierResponseDto getSupplierById(String supplierId) {
        return supplierMapper.mapEntityToResponse(findSupplierOrThrow(supplierId));
    }

    @Override
    public SupplierResponseDto getSupplierByCode(String code) {
        return supplierRepository.findByCodeIgnoreCase(code.trim().toUpperCase())
                .map(supplierMapper::mapEntityToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Tədarükçü tapılmadı"));
    }

    @Override
    @Transactional
    public SupplierResponseDto createSupplier(CreateSupplierRequestDto request) {
        validateUniqueCode(request.code().trim().toUpperCase());
        validateUniqueTaxId(trimOrNull(request.taxId()), null);

        SupplierEntity supplier = supplierMapper.mapCreateRequestToEntity(request);
        supplier.setCode(request.code().trim().toUpperCase());
        supplier.setName(request.name().trim());
        supplier.setTaxId(trimOrNull(request.taxId()));
        supplier.setPaymentTermsDays(request.paymentTermsDays() != null ? request.paymentTermsDays() : 0);
        supplier.setLeadTimeDays(request.leadTimeDays() != null ? request.leadTimeDays() : 1);
        supplier.setStatus(SupplierStatus.ACTIVE);

        return supplierMapper.mapEntityToResponse(supplierRepository.saveAndFlush(supplier));
    }

    @Override
    @Transactional
    public SupplierResponseDto updateSupplier(String supplierId, UpdateSupplierRequestDto request) {
        SupplierEntity supplier = findSupplierOrThrow(supplierId);
        validateUniqueTaxId(trimOrNull(request.taxId()), supplierId);

        supplierMapper.updateEntityFromRequest(request, supplier);
        supplier.setName(request.name().trim());
        if (request.taxId() != null) {
            supplier.setTaxId(trimOrNull(request.taxId()));
        }

        return supplierMapper.mapEntityToResponse(supplierRepository.saveAndFlush(supplier));
    }

    @Override
    @Transactional
    public SupplierResponseDto updateSupplierStatus(String supplierId, SupplierStatus newStatus) {
        if (newStatus == null) {
            throw new BadRequestException("Tədarükçü statusu boş ola bilməz");
        }

        SupplierEntity supplier = findSupplierOrThrow(supplierId);
        if (supplier.getStatus() == newStatus) {
            return supplierMapper.mapEntityToResponse(supplier);
        }

        validateStatusTransition(supplierId, newStatus);
        supplier.setStatus(newStatus);
        return supplierMapper.mapEntityToResponse(supplierRepository.saveAndFlush(supplier));
    }

    private void validateUniqueCode(String code) {
        if (supplierRepository.existsByCodeIgnoreCase(code)) {
            throw new ResourceAlreadyExistsException("Bu kodla tədarükçü artıq mövcuddur");
        }
    }

    private void validateUniqueTaxId(String taxId, String excludeId) {
        if (taxId == null) {
            return;
        }
        boolean exists = excludeId == null
                ? supplierRepository.existsByTaxId(taxId)
                : supplierRepository.existsByTaxIdAndIdNot(taxId, excludeId);
        if (exists) {
            throw new ResourceAlreadyExistsException("Bu VÖEN ilə tədarükçü artıq mövcuddur");
        }
    }

    private void validateStatusTransition(String supplierId, SupplierStatus targetStatus) {
        if (targetStatus != SupplierStatus.ACTIVE && purchaseOrderRepository.existsBySupplierIdAndStatusNotIn(
                supplierId, List.of(PurchaseOrderStatus.RECEIVED, PurchaseOrderStatus.CANCELLED))) {
            throw new ConflictException("Aktiv alış sifarişləri olan tədarükçü deaktiv və ya bloklana bilməz");
        }
    }

    private SupplierEntity findSupplierOrThrow(String supplierId) {
        return supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tədarükçü tapılmadı"));
    }

    private String normalizeSearchPattern(String keyword) {
        return (keyword != null && !keyword.isBlank()) ? "%" + keyword.trim().toLowerCase() + "%" : null;
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }
}