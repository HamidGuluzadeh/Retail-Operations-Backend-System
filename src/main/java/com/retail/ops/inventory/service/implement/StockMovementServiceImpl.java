package com.retail.ops.inventory.service.implement;

import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.dto.request.StockMovementFilterRequestDto;
import com.retail.ops.inventory.dto.response.StockMovementResponseDto;
import com.retail.ops.inventory.entity.StockMovementEntity;
import com.retail.ops.inventory.mapper.StockMovementMapper;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.inventory.repository.StockMovementRepository;
import com.retail.ops.inventory.service.StockMovementService;
import com.retail.ops.staff.repository.StoreRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class StockMovementServiceImpl implements StockMovementService {

    StockMovementRepository stockMovementRepository;
    StoreRepository storeRepository;
    StockMovementMapper stockMovementMapper;

    @Override
    public Page<StockMovementResponseDto> getMovements(StockMovementFilterRequestDto filter, Pageable pageable) {
        validateMovementFilter(filter);

        return stockMovementRepository.searchMovements(filter.storeId(), normalizeNullableId(filter.productId()),
                        filter.movementType(), filter.referenceType(), filter.fromDate(), filter.toDate(), pageable)
                .map(stockMovementMapper::mapEntityToResponse);
    }

    @Override
    public List<StockMovementResponseDto> getMovementsByReference(StockReferenceType referenceType, String referenceId) {
        List<StockMovementEntity> movements = stockMovementRepository
                .findAllByReferenceTypeAndReferenceIdOrderByCreatedAtAsc(referenceType, referenceId);
        return mapMovementsToResponses(movements);
    }

    private void validateMovementFilter(StockMovementFilterRequestDto filter) {
        if (!storeRepository.existsById(filter.storeId())) {
            throw new ResourceNotFoundException("Mağaza tapılmadı: " + filter.storeId());
        }
        if (filter.fromDate() != null && filter.toDate() != null && filter.fromDate().isAfter(filter.toDate())) {
            throw new BadRequestException("Başlanğıc tarixi bitiş tarixindən sonra ola bilməz");
        }
    }

    private List<StockMovementResponseDto> mapMovementsToResponses(List<StockMovementEntity> movements) {
        List<StockMovementResponseDto> responses = new ArrayList<>();
        for (StockMovementEntity movement : movements) {
            responses.add(stockMovementMapper.mapEntityToResponse(movement));
        }
        return responses;
    }

    private String normalizeNullableId(String id) {
        return (id != null && !id.isBlank()) ? id : null;
    }
}
