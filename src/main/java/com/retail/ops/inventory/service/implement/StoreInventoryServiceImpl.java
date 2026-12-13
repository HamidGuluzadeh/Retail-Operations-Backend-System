package com.retail.ops.inventory.service.implement;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.dto.request.AdjustStockRequestDto;
import com.retail.ops.inventory.dto.request.DeductStockRequestDto;
import com.retail.ops.inventory.dto.request.ReceiveStockRequestDto;
import com.retail.ops.inventory.dto.request.RestoreStockRequestDto;
import com.retail.ops.inventory.dto.request.ReturnWriteOffRequestDto;
import com.retail.ops.inventory.dto.request.UpdateStockThresholdsRequestDto;
import com.retail.ops.inventory.dto.response.StoreInventoryResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.entity.StockMovementEntity;
import com.retail.ops.inventory.entity.StoreInventoryEntity;
import com.retail.ops.inventory.mapper.InventoryBatchMapper;
import com.retail.ops.inventory.mapper.StockMovementMapper;
import com.retail.ops.inventory.mapper.StoreInventoryMapper;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.inventory.repository.InventoryBatchRepository;
import com.retail.ops.inventory.repository.StockMovementRepository;
import com.retail.ops.inventory.repository.StoreInventoryRepository;
import com.retail.ops.inventory.service.StoreInventoryService;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class StoreInventoryServiceImpl implements StoreInventoryService {

    StoreInventoryRepository storeInventoryRepository;
    InventoryBatchRepository inventoryBatchRepository;
    StockMovementRepository stockMovementRepository;
    StoreRepository storeRepository;
    ProductRepository productRepository;
    StoreProductRepository storeProductRepository;
    StoreInventoryMapper storeInventoryMapper;
    InventoryBatchMapper inventoryBatchMapper;
    StockMovementMapper stockMovementMapper;

    private record BalanceMutation(
            StoreInventoryEntity inventory,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter
    ) {
    }

    /**
     * Mənbə sənəd üzrə bir partiyanın (və ya partiyasız hissənin) bərpa oluna bilən payı.
     */
    private static final class RestorableSlice {
        final InventoryBatchEntity batch;
        BigDecimal deductedQuantity = BigDecimal.ZERO;
        BigDecimal deductedValue = BigDecimal.ZERO;
        BigDecimal restoredQuantity = BigDecimal.ZERO;

        RestorableSlice(InventoryBatchEntity batch) {
            this.batch = batch;
        }

        BigDecimal capacity() {
            return deductedQuantity.subtract(restoredQuantity).max(BigDecimal.ZERO);
        }

        BigDecimal unitCost() {
            return deductedValue.divide(deductedQuantity, 2, RoundingMode.HALF_UP);
        }
    }

    private static final String UNBATCHED_KEY = "";

    @Override
    public Page<StoreInventoryResponseDto> getStoreInventories(String storeId, String query, String categoryId,
            boolean lowStockOnly, Pageable pageable) {
        ensureStoreExists(storeId);
        return storeInventoryRepository.searchStoreInventories(storeId, normalizeSearchPattern(query),
                        normalizeNullableId(categoryId), lowStockOnly, pageable).map(storeInventoryMapper::mapEntityToResponse);
    }

    @Override
    public StoreInventoryResponseDto getStoreInventoryById(String storeInventoryId) {
        return storeInventoryMapper.mapEntityToResponse(findInventoryOrThrow(storeInventoryId));
    }

    @Override
    public StoreInventoryResponseDto getStoreInventoryByStoreAndProduct(String storeId, String productId) {
        return storeInventoryMapper.mapEntityToResponse(findInventoryByStoreAndProductOrThrow(storeId, productId));
    }

    @Override
    @Transactional
    public StoreInventoryResponseDto updateThresholds(String storeInventoryId, UpdateStockThresholdsRequestDto request) {
        StoreInventoryEntity inventory = findInventoryOrThrow(storeInventoryId);
        validateThresholds(request);

        storeInventoryMapper.mapUpdateThresholdsRequestToEntity(request, inventory);
        return storeInventoryMapper.mapEntityToResponse(storeInventoryRepository.saveAndFlush(inventory));
    }

    @Override
    @Transactional
    public StoreInventoryResponseDto adjustStock(AdjustStockRequestDto request) {
        switch (request.movementType()) {
            case ADJUSTMENT_IN -> processInboundAdjustment(request);
            case ADJUSTMENT_OUT, DAMAGE_WRITE_OFF, EXPIRY_WRITE_OFF, STOCKTAKE_CORRECTION ->
                    processOutboundAdjustment(request);
            default -> throw new BadRequestException(
                    "Bu əməliyyat növü birbaşa korreksiya ilə icra edilə bilməz: " + request.movementType()
            );
        }
        return getStoreInventoryByStoreAndProduct(request.storeId(), request.productId());
    }

    @Override
    @Transactional
    public void reserveStock(String storeId, String productId, BigDecimal quantity) {
        validatePositiveQuantity(quantity, "Rezervasiya miqdarı");
        StoreInventoryEntity inventory = findInventoryByStoreAndProductOrThrow(storeId, productId);

        BigDecimal available = calculateAvailableQuantity(inventory);
        if (available.compareTo(quantity) < 0) {
            throw new ConflictException("Kifayət qədər sərbəst qalıq yoxdur. Mövcud sərbəst qalıq: " + available);
        }

        inventory.setReservedQuantity(inventory.getReservedQuantity().add(quantity));
        storeInventoryRepository.saveAndFlush(inventory);
    }

    @Override
    @Transactional
    public void releaseReservedStock(String storeId, String productId, BigDecimal quantity) {
        validatePositiveQuantity(quantity, "Rezervasiya ləğv miqdarı");
        StoreInventoryEntity inventory = findInventoryByStoreAndProductOrThrow(storeId, productId);

        if (inventory.getReservedQuantity().compareTo(quantity) < 0) {
            throw new ConflictException("Ləğv edilən miqdar rezervasiya olunmuş miqdardan çoxdur");
        }

        inventory.setReservedQuantity(inventory.getReservedQuantity().subtract(quantity));
        storeInventoryRepository.saveAndFlush(inventory);
    }

    @Override
    @Transactional
    public void receiveStock(ReceiveStockRequestDto request) {
        validateReceiveRequest(request);
        StoreEntity store = findActiveStoreOrThrow(request.storeId());
        ProductEntity product = findReceivableProductOrThrow(request.productId());
        LocalDate effectiveExpiry = resolveAndValidateExpiryDate(request, product);

        BalanceMutation mutation = applyInboundBalanceAndWac(store, product, request);
        InventoryBatchEntity batch = upsertBatchOnReceive(store, product, request, effectiveExpiry);

        saveMovement(stockMovementMapper.toInboundMovement(
                store, product, batch, request, mutation.balanceBefore(), mutation.balanceAfter()
        ));
        activateStoreProductIfRestocked(store.getId(), product.getId(), mutation.inventory());
    }

    @Override
    @Transactional
    public void deductStock(DeductStockRequestDto request) {
        validateDeductRequest(request);
        StoreInventoryEntity inventory = findInventoryByStoreAndProductOrThrow(request.storeId(), request.productId());
        consumeOrVerifyStockAvailability(inventory, request);

        BigDecimal balanceAfter = executeOutboundAllocation(inventory, request);
        finalizeOutboundInventory(inventory, balanceAfter, request.movementType());
        markStoreProductOutOfStockIfDepleted(request.storeId(), request.productId(), inventory);
    }

    @Override
    @Transactional
    public void restoreStock(RestoreStockRequestDto request) {
        validateRestoreRequest(request);
        StoreInventoryEntity inventory = findInventoryByStoreAndProductOrThrow(request.storeId(), request.productId());

        Map<String, RestorableSlice> slices = collectRestorableSlices(request);
        BigDecimal balanceAfter = slices.isEmpty()
                ? restoreUnbatchedWithoutSource(inventory, request)
                : restoreIntoSourceSlices(inventory, request, slices);

        inventory.setQuantityOnHand(balanceAfter);
        storeInventoryRepository.saveAndFlush(inventory);
        activateStoreProductIfRestocked(request.storeId(), request.productId(), inventory);
    }

    @Override
    @Transactional
    public void recordReturnWriteOff(ReturnWriteOffRequestDto request) {
        if (!isWriteOffMovement(request.writeOffType())) {
            throw new BadRequestException("Silinmə üçün uyğun olmayan hərəkət növü: " + request.writeOffType());
        }
        validatePositiveQuantity(request.quantity(), "Silinən miqdar");
        StoreInventoryEntity inventory = findInventoryByStoreAndProductOrThrow(request.storeId(), request.productId());

        BigDecimal balance = inventory.getQuantityOnHand();
        BigDecimal balanceWithReturn = balance.add(request.quantity());
        saveMovement(stockMovementMapper.toReturnInMovement(inventory, request, balance, balanceWithReturn));
        saveMovement(stockMovementMapper.toReturnWriteOffMovement(inventory, request, balanceWithReturn, balance));
    }

    private Map<String, RestorableSlice> collectRestorableSlices(RestoreStockRequestDto request) {
        List<StockMovementEntity> sourceMovements = stockMovementRepository
                .findAllByReferenceTypeAndReferenceIdAndProductIdOrderByCreatedAtAsc(
                        request.sourceReferenceType(), request.sourceReferenceId(), request.productId()
                ).stream()
                .filter(movement -> movement.getQuantity().signum() < 0)
                .toList();

        Map<String, RestorableSlice> slices = new LinkedHashMap<>();
        Set<String> sourceMovementIds = new LinkedHashSet<>();
        for (StockMovementEntity movement : sourceMovements) {
            sourceMovementIds.add(movement.getId());
            BigDecimal quantity = movement.getQuantity().negate();
            RestorableSlice slice = slices.computeIfAbsent(resolveSliceKey(movement.getBatch()),
                    key -> new RestorableSlice(movement.getBatch()));
            slice.deductedQuantity = slice.deductedQuantity.add(quantity);
            slice.deductedValue = slice.deductedValue.add(quantity.multiply(movement.getUnitCost()));
        }
        if (slices.isEmpty()) {
            return slices;
        }

        Set<String> restoreReferenceIds = new LinkedHashSet<>(
                Objects.requireNonNullElse(request.priorRestoreReferenceIds(), Collections.emptyList())
        );
        restoreReferenceIds.add(request.referenceId());

        // Eyni mənbəyə aid əvvəlki bərpa sənədlərinin hərəkətləri (zayi ilə bağlanmış qaytarmalar netdə 0 verir).
        stockMovementRepository.findAllByReferenceTypeAndReferenceIdInAndProductIdOrderByCreatedAtAsc(
                        request.referenceType(), restoreReferenceIds, request.productId()
                ).stream()
                .filter(movement -> !sourceMovementIds.contains(movement.getId()))
                .forEach(movement -> {
                    RestorableSlice slice = slices.get(resolveSliceKey(movement.getBatch()));
                    if (slice != null) {
                        slice.restoredQuantity = slice.restoredQuantity.add(movement.getQuantity());
                    }
                });
        return slices;
    }

    private BigDecimal restoreIntoSourceSlices(StoreInventoryEntity inventory, RestoreStockRequestDto request,
                                               Map<String, RestorableSlice> slices) {
        // Məxaricin tərs ardıcıllığı ilə: əvvəl ən son çıxılan partiyalar, partiyasız hissə ən sonda.
        // Məxaric orta maya dəyərini dəyişmədiyi üçün onun geri alınması da orta mayanı dəyişmir;
        // hərəkətdə isə partiyanın məxaric zamanı istifadə olunmuş maya dəyəri saxlanılır.
        List<RestorableSlice> ordered = new ArrayList<>(slices.values());
        Collections.reverse(ordered);
        ordered.sort((left, right) -> Boolean.compare(left.batch == null, right.batch == null));

        BigDecimal totalCapacity = ordered.stream()
                .map(RestorableSlice::capacity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalCapacity.compareTo(request.quantity()) < 0) {
            throw new ConflictException("Bərpa edilən miqdar mənbə sənəd üzrə çıxılmış miqdarı aşır. Bərpa oluna bilən qalıq: "
                    + totalCapacity);
        }

        BigDecimal runningBalance = inventory.getQuantityOnHand();
        BigDecimal remainingToRestore = request.quantity();
        for (RestorableSlice slice : ordered) {
            if (remainingToRestore.signum() <= 0) {
                break;
            }
            BigDecimal allocated = slice.capacity().min(remainingToRestore);
            if (allocated.signum() <= 0) {
                continue;
            }

            BigDecimal unitCost = slice.unitCost();
            BigDecimal balanceAfterSlice = runningBalance.add(allocated);
            if (slice.batch != null) {
                returnToBatch(slice.batch, allocated);
            }
            saveMovement(stockMovementMapper.toRestoreMovement(
                    inventory, slice.batch, request, allocated, unitCost, runningBalance, balanceAfterSlice
            ));

            runningBalance = balanceAfterSlice;
            remainingToRestore = remainingToRestore.subtract(allocated);
        }
        return runningBalance;
    }

    private BigDecimal restoreUnbatchedWithoutSource(StoreInventoryEntity inventory, RestoreStockRequestDto request) {
        // Mənbə sənəd üzrə stok hərəkəti tapılmadıqda (köhnə məlumatlar) miqdar partiyasız, orta maya ilə bərpa olunur.
        BigDecimal balanceBefore = inventory.getQuantityOnHand();
        BigDecimal balanceAfter = balanceBefore.add(request.quantity());
        saveMovement(stockMovementMapper.toRestoreMovement(
                inventory, null, request, request.quantity(), inventory.getAverageCost(), balanceBefore, balanceAfter
        ));
        return balanceAfter;
    }

    private void returnToBatch(InventoryBatchEntity batch, BigDecimal quantity) {
        batch.setRemainingQuantity(batch.getRemainingQuantity().add(quantity));
        if (batch.getStatus() == BatchStatus.DEPLETED) {
            boolean expired = batch.getExpiryDate() != null && !batch.getExpiryDate().isAfter(LocalDate.now());
            batch.setStatus(expired ? BatchStatus.EXPIRED : resolveBatchStatus(batch.getExpiryDate()));
        }
        inventoryBatchRepository.saveAndFlush(batch);
    }

    private String resolveSliceKey(InventoryBatchEntity batch) {
        return batch != null ? batch.getId() : UNBATCHED_KEY;
    }

    private void validateRestoreRequest(RestoreStockRequestDto request) {
        if (request.movementType() != StockMovementType.POS_RETURN
                && request.movementType() != StockMovementType.TRANSFER_IN
                && request.movementType() != StockMovementType.ADJUSTMENT_IN) {
            throw new BadRequestException("Bərpa üçün uyğun olmayan hərəkət növü: " + request.movementType());
        }
        validatePositiveQuantity(request.quantity(), "Bərpa edilən miqdar");
    }

    private void processInboundAdjustment(AdjustStockRequestDto request) {
        BigDecimal effectiveCost = resolveAdjustmentUnitCost(request);
        receiveStock(storeInventoryMapper.toInboundReceiveRequest(request, effectiveCost));
    }

    private void processOutboundAdjustment(AdjustStockRequestDto request) {
        String explicitBatchId = resolveExplicitBatchIdByNumber(
                request.storeId(), request.productId(), request.batchNumber()
        );
        StockReferenceType referenceType = resolveAdjustmentReferenceType(request.movementType());
        deductStock(storeInventoryMapper.toOutboundDeductRequest(request, explicitBatchId, referenceType));
    }

    private BalanceMutation applyInboundBalanceAndWac(StoreEntity store, ProductEntity product,
                                                      ReceiveStockRequestDto request) {
        StoreInventoryEntity inventory = findOrInitializeInventory(store, product, request.unitCost());
        BigDecimal balanceBefore = inventory.getQuantityOnHand();
        BigDecimal balanceAfter = balanceBefore.add(request.quantity());
        BigDecimal updatedAverageCost = calculateWeightedAverageCost(
                balanceBefore, inventory.getAverageCost(), request.quantity(), request.unitCost(), balanceAfter
        );

        inventory.setQuantityOnHand(balanceAfter);
        inventory.setAverageCost(updatedAverageCost);
        if (request.movementType() == StockMovementType.STOCKTAKE_CORRECTION) {
            inventory.setLastCountedAt(Instant.now());
        }

        StoreInventoryEntity saved = storeInventoryRepository.saveAndFlush(inventory);
        return new BalanceMutation(saved, balanceBefore, balanceAfter);
    }

    private InventoryBatchEntity upsertBatchOnReceive(StoreEntity store, ProductEntity product,
                                                      ReceiveStockRequestDto request, LocalDate effectiveExpiry) {
        if (request.batchNumber() == null || request.batchNumber().isBlank()) {
            return null;
        }

        String normalizedBatch = request.batchNumber().trim().toUpperCase();
        return inventoryBatchRepository
                .findByStoreIdAndProductIdAndBatchNumber(store.getId(), product.getId(), normalizedBatch)
                .map(existing -> updateExistingBatchOnReceive(existing, request.quantity(), request.unitCost()))
                .orElseGet(() -> createNewBatchOnReceive(store, product, normalizedBatch, request, effectiveExpiry));
    }

    private void consumeOrVerifyStockAvailability(StoreInventoryEntity inventory, DeductStockRequestDto request) {
        if (request.consumeReservation()) {
            if (inventory.getReservedQuantity().compareTo(request.quantity()) < 0) {
                throw new ConflictException("Rezervasiya olunmuş miqdar kifayət deyil");
            }
            if (inventory.getQuantityOnHand().compareTo(request.quantity()) < 0) {
                throw new ConflictException("Anbarda kifayət qədər fiziki qalıq yoxdur");
            }
            inventory.setReservedQuantity(inventory.getReservedQuantity().subtract(request.quantity()));
            return;
        }

        BigDecimal available = calculateAvailableQuantity(inventory);
        if (available.compareTo(request.quantity()) < 0) {
            throw new ConflictException("Kifayət qədər sərbəst stok yoxdur. Mövcud sərbəst qalıq: " + available);
        }
    }

    private BigDecimal executeOutboundAllocation(StoreInventoryEntity inventory, DeductStockRequestDto request) {
        boolean isWriteOff = isWriteOffMovement(request.movementType());
        if (request.explicitBatchId() != null && !request.explicitBatchId().isBlank()) {
            return deductFromExplicitBatch(inventory, request, isWriteOff);
        }
        return deductAcrossFefoBatches(inventory, request, isWriteOff);
    }

    private void finalizeOutboundInventory(
            StoreInventoryEntity inventory,
            BigDecimal balanceAfter,
            StockMovementType movementType
    ) {
        inventory.setQuantityOnHand(balanceAfter);
        if (movementType == StockMovementType.STOCKTAKE_CORRECTION) {
            inventory.setLastCountedAt(Instant.now());
        }
        storeInventoryRepository.saveAndFlush(inventory);
    }

    private BigDecimal deductFromExplicitBatch(StoreInventoryEntity inventory, DeductStockRequestDto request,
                                               boolean isWriteOff) {
        InventoryBatchEntity batch = findAndValidateExplicitBatch(request, isWriteOff);
        BigDecimal runningBalance = inventory.getQuantityOnHand();
        BigDecimal balanceAfter = runningBalance.subtract(request.quantity());

        consumeFromSingleBatch(batch, request.quantity());
        inventoryBatchRepository.saveAndFlush(batch);
        saveMovement(stockMovementMapper.toOutboundMovement(
                inventory, batch, request, request.quantity(), runningBalance, balanceAfter
        ));
        return balanceAfter;
    }

    private BigDecimal deductAcrossFefoBatches(StoreInventoryEntity inventory, DeductStockRequestDto request,
                                               boolean isWriteOff) {
        List<BatchStatus> allowedStatuses = isWriteOff
                ? List.of(BatchStatus.EXPIRED, BatchStatus.EXPIRING_SOON, BatchStatus.ACTIVE)
                : List.of(BatchStatus.EXPIRING_SOON, BatchStatus.ACTIVE);

        List<InventoryBatchEntity> batches = inventoryBatchRepository
                .findAllocatableBatchesFefo(request.storeId(), request.productId(), allowedStatuses);

        BigDecimal runningBalance = inventory.getQuantityOnHand();
        BigDecimal remainingToDeduct = request.quantity();
        LocalDate today = LocalDate.now();
        List<InventoryBatchEntity> modifiedBatches = new ArrayList<>();

        for (InventoryBatchEntity batch : batches) {
            if (remainingToDeduct.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (!isWriteOff && batch.getExpiryDate() != null && !batch.getExpiryDate().isAfter(today)) {
                continue;
            }

            BigDecimal allocated = batch.getRemainingQuantity().min(remainingToDeduct);
            BigDecimal balanceAfterSlice = runningBalance.subtract(allocated);

            consumeFromSingleBatch(batch, allocated);
            modifiedBatches.add(batch);
            saveMovement(stockMovementMapper.toOutboundMovement(
                    inventory, batch, request, allocated, runningBalance, balanceAfterSlice
            ));

            runningBalance = balanceAfterSlice;
            remainingToDeduct = remainingToDeduct.subtract(allocated);
        }

        if (!modifiedBatches.isEmpty()) {
            inventoryBatchRepository.saveAllAndFlush(modifiedBatches);
        }

        if (remainingToDeduct.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal balanceAfterUnbatched = runningBalance.subtract(remainingToDeduct);
            saveMovement(stockMovementMapper.toOutboundMovement(
                    inventory, null, request, remainingToDeduct, runningBalance, balanceAfterUnbatched
            ));
            runningBalance = balanceAfterUnbatched;
        }

        return runningBalance;
    }

    private InventoryBatchEntity findAndValidateExplicitBatch(DeductStockRequestDto request, boolean isWriteOff) {
        InventoryBatchEntity batch = inventoryBatchRepository.findWithDetailsById(request.explicitBatchId())
                .orElseThrow(() -> new ResourceNotFoundException("Partiya tapılmadı: " + request.explicitBatchId()));

        if (!batch.getStore().getId().equals(request.storeId()) || !batch.getProduct().getId().equals(request.productId())) {
            throw new BadRequestException("Partiya göstərilən mağaza və ya məhsula aid deyil");
        }
        if (batch.getStatus() == BatchStatus.DEPLETED || batch.getStatus() == BatchStatus.QUARANTINED) {
            throw new ConflictException("Tükənmiş və ya karantində olan partiyadan çıxış edilə bilməz");
        }
        if (!isWriteOff && batch.getStatus() == BatchStatus.EXPIRED) {
            throw new ConflictException("Müddəti bitmiş partiyadan satış/transfer çıxışı edilə bilməz");
        }
        if (batch.getRemainingQuantity().compareTo(request.quantity()) < 0) {
            throw new ConflictException("Seçilmiş partiyada kifayət qədər qalıq yoxdur");
        }
        return batch;
    }

    private void consumeFromSingleBatch(InventoryBatchEntity batch, BigDecimal quantity) {
        BigDecimal newRemaining = batch.getRemainingQuantity().subtract(quantity);
        batch.setRemainingQuantity(newRemaining);
        if (newRemaining.compareTo(BigDecimal.ZERO) == 0) {
            batch.setStatus(BatchStatus.DEPLETED);
        }
    }

    private InventoryBatchEntity updateExistingBatchOnReceive(InventoryBatchEntity batch, BigDecimal quantity,
                                                              BigDecimal unitCost) {
        if (batch.getStatus() == BatchStatus.EXPIRED || batch.getStatus() == BatchStatus.QUARANTINED) {
            throw new ConflictException("Müddəti bitmiş və ya karantində olan partiyaya mal əlavə edilə bilməz");
        }

        batch.setInitialQuantity(batch.getInitialQuantity().add(quantity));
        batch.setRemainingQuantity(batch.getRemainingQuantity().add(quantity));
        batch.setUnitCost(unitCost);
        if (batch.getStatus() == BatchStatus.DEPLETED) {
            batch.setStatus(resolveBatchStatus(batch.getExpiryDate()));
        }
        return inventoryBatchRepository.saveAndFlush(batch);
    }

    private InventoryBatchEntity createNewBatchOnReceive(StoreEntity store, ProductEntity product, String normalizedBatch,
                                                         ReceiveStockRequestDto request, LocalDate effectiveExpiry) {
        if (effectiveExpiry != null && !effectiveExpiry.isAfter(LocalDate.now())) {
            throw new BadRequestException("Son istifadə tarixi keçmiş partiya qəbul edilə bilməz");
        }
        BatchStatus status = resolveBatchStatus(effectiveExpiry);
        InventoryBatchEntity batch = inventoryBatchMapper.toNewBatch(store, product, normalizedBatch, request, effectiveExpiry, status);
        batch.setCreatedBy(resolveCurrentAuditor());
        return inventoryBatchRepository.saveAndFlush(batch);
    }

    private void activateStoreProductIfRestocked(String storeId, String productId, StoreInventoryEntity inventory) {
        if (calculateAvailableQuantity(inventory).compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        storeProductRepository.findByStoreIdAndProductId(storeId, productId)
                .ifPresent(storeProduct -> {
                    if (storeProduct.getStatus() == StoreProductStatus.OUT_OF_STOCK) {
                        storeProduct.setStatus(StoreProductStatus.ACTIVE);
                        storeProductRepository.saveAndFlush(storeProduct);
                    }
                });
    }

    private void markStoreProductOutOfStockIfDepleted(String storeId, String productId, StoreInventoryEntity inventory) {
        if (calculateAvailableQuantity(inventory).compareTo(BigDecimal.ZERO) > 0) {
            return;
        }
        storeProductRepository.findByStoreIdAndProductId(storeId, productId)
                .ifPresent(storeProduct -> {
                    if (storeProduct.getStatus() == StoreProductStatus.ACTIVE) {
                        storeProduct.setStatus(StoreProductStatus.OUT_OF_STOCK);
                        storeProductRepository.saveAndFlush(storeProduct);
                    }
                });
    }

    private BigDecimal resolveAdjustmentUnitCost(AdjustStockRequestDto request) {
        if (request.unitCost() != null) {
            return request.unitCost();
        }
        return storeInventoryRepository.findByStoreIdAndProductId(request.storeId(), request.productId())
                .map(StoreInventoryEntity::getAverageCost)
                .orElseGet(() -> productRepository.findById(request.productId())
                        .map(ProductEntity::getCostPrice)
                        .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı: " + request.productId())));
    }

    private String resolveExplicitBatchIdByNumber(String storeId, String productId, String batchNumber) {
        if (batchNumber == null || batchNumber.isBlank()) {
            return null;
        }
        return inventoryBatchRepository
                .findByStoreIdAndProductIdAndBatchNumber(storeId, productId, batchNumber.trim().toUpperCase())
                .map(InventoryBatchEntity::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Partiya tapılmadı: " + batchNumber));
    }

    private StockReferenceType resolveAdjustmentReferenceType(StockMovementType movementType) {
        return switch (movementType) {
            case DAMAGE_WRITE_OFF, EXPIRY_WRITE_OFF -> StockReferenceType.WRITE_OFF;
            case STOCKTAKE_CORRECTION -> StockReferenceType.STOCKTAKE;
            default -> StockReferenceType.MANUAL_ADJUSTMENT;
        };
    }

    private LocalDate resolveAndValidateExpiryDate(ReceiveStockRequestDto request, ProductEntity product) {
        LocalDate effectiveExpiry = request.expiryDate();
        if (effectiveExpiry == null && request.manufactureDate() != null && product.getShelfLifeDays() != null) {
            effectiveExpiry = request.manufactureDate().plusDays(product.getShelfLifeDays());
        }
        if (request.manufactureDate() != null && effectiveExpiry != null && effectiveExpiry.isBefore(request.manufactureDate())) {
            throw new BadRequestException("Son istifadə tarixi istehsal tarixindən əvvəl ola bilməz");
        }
        boolean requiresExpiry = product.getStorageCondition() == StorageCondition.CHILLED
                || product.getStorageCondition() == StorageCondition.FROZEN;
        if (requiresExpiry && effectiveExpiry == null) {
            throw new BadRequestException("Soyudulmuş və dondurulmuş məhsullar üçün son istifadə tarixi mütləqdir");
        }
        return effectiveExpiry;
    }

    private BigDecimal calculateWeightedAverageCost(BigDecimal balanceBefore, BigDecimal currentAvgCost, BigDecimal incomingQuantity,
                                                    BigDecimal incomingUnitCost, BigDecimal balanceAfter) {
        if (balanceBefore.compareTo(BigDecimal.ZERO) == 0) {
            return incomingUnitCost;
        }
        BigDecimal currentTotalValue = balanceBefore.multiply(currentAvgCost);
        BigDecimal incomingTotalValue = incomingQuantity.multiply(incomingUnitCost);
        return currentTotalValue.add(incomingTotalValue).divide(balanceAfter, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateAvailableQuantity(StoreInventoryEntity inventory) {
        return inventory.getQuantityOnHand().subtract(inventory.getReservedQuantity());
    }

    private BatchStatus resolveBatchStatus(LocalDate expiryDate) {
        if (expiryDate != null && !expiryDate.isAfter(LocalDate.now().plusDays(7))) {
            return BatchStatus.EXPIRING_SOON;
        }
        return BatchStatus.ACTIVE;
    }

    private boolean isWriteOffMovement(StockMovementType movementType) {
        return movementType == StockMovementType.EXPIRY_WRITE_OFF
                || movementType == StockMovementType.DAMAGE_WRITE_OFF;
    }

    private void validateThresholds(UpdateStockThresholdsRequestDto request) {
        if (request.maxStockLevel() != null && request.maxStockLevel().compareTo(request.minStockLevel()) < 0) {
            throw new BadRequestException("Maksimum stok həddi minimum stok həddindən kiçik ola bilməz");
        }
    }

    private void validateReceiveRequest(ReceiveStockRequestDto request) {
        boolean isInbound = switch (request.movementType()) {
            case SUPPLY_RECEIPT, POS_RETURN, TRANSFER_IN, ADJUSTMENT_IN, STOCKTAKE_CORRECTION -> true;
            default -> false;
        };
        if (!isInbound) {
            throw new BadRequestException("Daxilolma üçün uyğun olmayan hərəkət növü: " + request.movementType());
        }
        validatePositiveQuantity(request.quantity(), "Daxil olan miqdar");
        if (request.unitCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Vahid maya dəyəri mənfi ola bilməz");
        }
    }

    private void validateDeductRequest(DeductStockRequestDto request) {
        boolean isOutbound = switch (request.movementType()) {
            case POS_SALE, TRANSFER_OUT, ADJUSTMENT_OUT, DAMAGE_WRITE_OFF, EXPIRY_WRITE_OFF, STOCKTAKE_CORRECTION -> true;
            default -> false;
        };
        if (!isOutbound) {
            throw new BadRequestException("Məxaric üçün uyğun olmayan hərəkət növü: " + request.movementType());
        }
        validatePositiveQuantity(request.quantity(), "Çıxılan miqdar");
    }

    private void validatePositiveQuantity(BigDecimal quantity, String fieldLabel) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException(fieldLabel + " 0-dan böyük olmalıdır");
        }
    }

    private StoreInventoryEntity findOrInitializeInventory(StoreEntity store, ProductEntity product, BigDecimal initialCost) {
        return storeInventoryRepository.findByStoreIdAndProductId(store.getId(), product.getId())
                .orElseGet(() -> {
                    StoreInventoryEntity inventory = storeInventoryMapper.toInitialInventory(store, product, initialCost);
                    inventory.setCreatedBy(resolveCurrentAuditor());
                    return inventory;
                });
    }

    private StoreInventoryEntity findInventoryOrThrow(String storeInventoryId) {
        return storeInventoryRepository.findWithDetailsById(storeInventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Stok qeydi tapılmadı"));
    }

    private StoreInventoryEntity findInventoryByStoreAndProductOrThrow(String storeId, String productId) {
        return storeInventoryRepository.findByStoreIdAndProductId(storeId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağazada bu məhsul üzrə stok qeydi tapılmadı"));
    }

    private StoreEntity findActiveStoreOrThrow(String storeId) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız ACTIVE statuslu mağazaya stok qəbul edilə bilər");
        }
        return store;
    }

    private ProductEntity findReceivableProductOrThrow(String productId) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));
        if (product.getStatus() == ProductStatus.DISCONTINUED) {
            throw new ConflictException("DISCONTINUED statuslu məhsul anbara qəbul edilə bilməz");
        }
        return product;
    }

    private void saveMovement(StockMovementEntity movement) {
        movement.setCreatedBy(resolveCurrentAuditor());
        stockMovementRepository.saveAndFlush(movement);
    }

    private String resolveCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "SYSTEM";
        }
        String name = auth.getName();
        return name.length() <= 36 ? name : name.substring(0, 36);
    }

    private void ensureStoreExists(String storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }
    }

    private String normalizeSearchPattern(String query) {
        return (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
    }

    private String normalizeNullableId(String id) {
        return (id != null && !id.isBlank()) ? id : null;
    }
}