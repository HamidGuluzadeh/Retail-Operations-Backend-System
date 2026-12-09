package com.retail.ops.inventory.service.implement;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.dto.request.*;
import com.retail.ops.inventory.dto.response.StockTransferResponseDto;
import com.retail.ops.inventory.entity.InventoryBatchEntity;
import com.retail.ops.inventory.entity.StockTransferEntity;
import com.retail.ops.inventory.entity.StockTransferItemEntity;
import com.retail.ops.inventory.entity.StoreInventoryEntity;
import com.retail.ops.inventory.mapper.StockTransferMapper;
import com.retail.ops.inventory.model.BatchStatus;
import com.retail.ops.inventory.model.TransferStatus;
import com.retail.ops.inventory.repository.InventoryBatchRepository;
import com.retail.ops.inventory.repository.StockTransferItemRepository;
import com.retail.ops.inventory.repository.StockTransferRepository;
import com.retail.ops.inventory.repository.StoreInventoryRepository;
import com.retail.ops.inventory.service.StockTransferService;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true)
public class StockTransferServiceImpl implements StockTransferService {

    StockTransferRepository stockTransferRepository;
    StockTransferItemRepository stockTransferItemRepository;
    StoreRepository storeRepository;
    ProductRepository productRepository;
    StoreProductRepository storeProductRepository;
    StoreInventoryRepository storeInventoryRepository;
    InventoryBatchRepository inventoryBatchRepository;
    StoreInventoryService storeInventoryService;
    StockTransferMapper stockTransferMapper;

    @Override
    public Page<StockTransferResponseDto> getTransfers(String sourceStoreId, String targetStoreId, TransferStatus status,
                                                       String query, Pageable pageable) {
        Page<StockTransferEntity> page = stockTransferRepository.searchTransfers(normalizeNullableId(sourceStoreId),
                normalizeNullableId(targetStoreId),
                status,
                normalizeSearchPattern(query),
                pageable
        );
        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        Map<String, List<StockTransferItemEntity>> itemsByTransferId = loadItemsGroupedByTransferId(page.getContent());
        return page.map(transfer -> stockTransferMapper.mapEntityToResponse(
                transfer,
                itemsByTransferId.getOrDefault(transfer.getId(), List.of())
        ));
    }

    @Override
    public StockTransferResponseDto getTransferById(String transferId) {
        return mapWithItems(findTransferOrThrow(transferId));
    }

    @Override
    public StockTransferResponseDto getTransferByNumber(String transferNumber) {
        String normalizedNumber = transferNumber.trim().toUpperCase();
        StockTransferEntity transfer = stockTransferRepository.findByTransferNumber(normalizedNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer sənədi tapılmadı: " + normalizedNumber));
        return mapWithItems(transfer);
    }

    @Override
    @Transactional
    public StockTransferResponseDto createTransfer(CreateStockTransferRequestDto request) {
        validateDistinctStores(request.sourceStoreId(), request.targetStoreId());
        StoreEntity sourceStore = findActiveStoreOrThrow(request.sourceStoreId(), "Göndərən");
        StoreEntity targetStore = findActiveStoreOrThrow(request.targetStoreId(), "Qəbul edən");

        StockTransferEntity savedTransfer = persistTransferHeader(request, sourceStore, targetStore);
        List<StockTransferItemEntity> savedItems = createTransferItems(savedTransfer, request.items());
        return stockTransferMapper.mapEntityToResponse(savedTransfer, savedItems);
    }

    @Override
    @Transactional
    public StockTransferResponseDto updateTransfer(String transferId, UpdateStockTransferRequestDto request) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.DRAFT, "Yalnız DRAFT statuslu transfer sənədi redaktə edilə bilər"
        );

        stockTransferMapper.mapUpdateRequestToEntity(request, transfer);
        transfer.setNotes(trimOrNull(request.notes()));
        return mapWithItems(stockTransferRepository.saveAndFlush(transfer));
    }

    @Override
    @Transactional
    public StockTransferResponseDto addOrUpdateTransferItem(String transferId, StockTransferItemRequestDto request) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.DRAFT, "Yalnız DRAFT statuslu transfer sənədinə məhsul əlavə/redaktə edilə bilər"
        );

        StockTransferItemEntity preparedItem = buildValidatedTransferItem(transfer, request);
        upsertTransferItem(transferId, preparedItem);
        return mapWithItems(transfer);
    }

    @Override
    @Transactional
    public StockTransferResponseDto removeTransferItem(String transferId, String itemId) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.DRAFT, "Yalnız DRAFT statuslu transfer sənədindən məhsul silinə bilər"
        );
        StockTransferItemEntity item = findTransferItemOrThrow(itemId, transferId);
        ensureMinimumItemsRemain(transferId);

        stockTransferItemRepository.delete(item);
        stockTransferItemRepository.flush();
        return mapWithItems(transfer);
    }

    @Override
    @Transactional
    public StockTransferResponseDto approveTransfer(String transferId) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.DRAFT, "Yalnız DRAFT statuslu transfer təsdiqlənə bilər"
        );
        List<StockTransferItemEntity> items = findNonEmptyTransferItems(transferId);

        reserveTransferItems(transfer.getSourceStore().getId(), items);

        transfer.setStatus(TransferStatus.APPROVED);
        transfer.setApprovedAt(Instant.now());
        transfer.setApprovedBy(resolveCurrentAuditor());
        return mapWithItems(stockTransferRepository.saveAndFlush(transfer));
    }

    @Override
    @Transactional
    public StockTransferResponseDto shipTransfer(String transferId, ShipStockTransferRequestDto request) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.APPROVED, "Yalnız APPROVED statuslu transfer göndərişə çıxarıla bilər"
        );
        List<StockTransferItemEntity> items = stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transferId);
        Map<String, BigDecimal> shippedQtyMap = resolveShippedQuantities(items, request);

        processShipmentLines(transfer, items, shippedQtyMap);

        transfer.setStatus(TransferStatus.IN_TRANSIT);
        transfer.setShippedAt(Instant.now());
        transfer.setShippedBy(resolveCurrentAuditor());
        return mapWithItems(stockTransferRepository.saveAndFlush(transfer));
    }

    @Override
    @Transactional
    public StockTransferResponseDto receiveTransfer(String transferId, ReceiveStockTransferRequestDto request) {
        StockTransferEntity transfer = findTransferByStatusOrThrow(
                transferId, TransferStatus.IN_TRANSIT, "Yalnız IN_TRANSIT statuslu transfer qəbul edilə bilər"
        );
        List<StockTransferItemEntity> items = stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transferId);
        Map<String, ReceiveTransferItemRequestDto> receiveMap = indexReceiveItemRequests(request.items());

        processReceiptLines(transfer, items, receiveMap);

        transfer.setStatus(TransferStatus.RECEIVED);
        transfer.setReceivedAt(Instant.now());
        transfer.setReceivedBy(resolveCurrentAuditor());
        return mapWithItems(stockTransferRepository.saveAndFlush(transfer));
    }

    @Override
    @Transactional
    public StockTransferResponseDto cancelTransfer(String transferId, String reason) {
        validateCancellationReason(reason);
        StockTransferEntity transfer = findCancellableTransferOrThrow(transferId);

        if (transfer.getStatus() == TransferStatus.APPROVED) {
            releaseTransferReservations(transfer.getSourceStore().getId(), transferId);
        }

        transfer.setNotes(appendCancellationReason(transfer.getNotes(), reason));
        transfer.setStatus(TransferStatus.CANCELLED);
        return mapWithItems(stockTransferRepository.saveAndFlush(transfer));
    }

    private Map<String, List<StockTransferItemEntity>> loadItemsGroupedByTransferId(List<StockTransferEntity> transfers) {
        List<String> transferIds = new ArrayList<>();
        for (StockTransferEntity transfer : transfers) {
            transferIds.add(transfer.getId());
        }

        Map<String, List<StockTransferItemEntity>> itemMap = new HashMap<>();
        for (StockTransferItemEntity item : stockTransferItemRepository.findAllByTransferIdInOrderByCreatedAtAsc(transferIds)) {
            itemMap.computeIfAbsent(item.getTransfer().getId(), key -> new ArrayList<>()).add(item);
        }
        return itemMap;
    }

    private StockTransferEntity persistTransferHeader(CreateStockTransferRequestDto request, StoreEntity sourceStore,
                                                      StoreEntity targetStore) {
        StockTransferEntity transfer = stockTransferMapper.mapCreateRequestToEntity(request);
        transfer.setTransferNumber(generateTransferNumber());
        transfer.setSourceStore(sourceStore);
        transfer.setTargetStore(targetStore);
        transfer.setStatus(TransferStatus.DRAFT);
        transfer.setNotes(trimOrNull(request.notes()));
        return stockTransferRepository.saveAndFlush(transfer);
    }

    private List<StockTransferItemEntity> createTransferItems(StockTransferEntity transfer,
                                                              List<StockTransferItemRequestDto> itemRequests) {
        Set<String> seenProductIds = new HashSet<>();
        List<StockTransferItemEntity> items = new ArrayList<>();

        for (StockTransferItemRequestDto itemReq : itemRequests) {
            if (!seenProductIds.add(itemReq.productId())) {
                throw new BadRequestException("Transfer sənədində təkrarlanan məhsul var: " + itemReq.productId());
            }
            items.add(buildValidatedTransferItem(transfer, itemReq));
        }
        return stockTransferItemRepository.saveAllAndFlush(items);
    }

    private void upsertTransferItem(String transferId, StockTransferItemEntity preparedItem) {
        StockTransferItemEntity existing = findExistingItemByProduct(transferId, preparedItem.getProduct().getId());
        if (existing != null) {
            existing.setBatch(preparedItem.getBatch());
            existing.setRequestedQuantity(preparedItem.getRequestedQuantity());
            existing.setUnitCost(preparedItem.getUnitCost());
            stockTransferItemRepository.saveAndFlush(existing);
            return;
        }
        stockTransferItemRepository.saveAndFlush(preparedItem);
    }

    private void reserveTransferItems(String sourceStoreId, List<StockTransferItemEntity> items) {
        for (StockTransferItemEntity item : items) {
            storeInventoryService.reserveStock(sourceStoreId, item.getProduct().getId(), item.getRequestedQuantity());
        }
    }

    private void processShipmentLines(StockTransferEntity transfer, List<StockTransferItemEntity> items,
                                      Map<String, BigDecimal> shippedQtyMap) {
        BigDecimal totalShipped = BigDecimal.ZERO;

        for (StockTransferItemEntity item : items) {
            BigDecimal shippedQty = extractAndValidateShippedQty(item, shippedQtyMap);
            storeInventoryService.releaseReservedStock(
                    transfer.getSourceStore().getId(), item.getProduct().getId(), item.getRequestedQuantity()
            );

            if (shippedQty.compareTo(BigDecimal.ZERO) > 0) {
                storeInventoryService.deductStock(stockTransferMapper.toTransferOutRequest(transfer, item, shippedQty));
            }

            item.setShippedQuantity(shippedQty);
            totalShipped = totalShipped.add(shippedQty);
        }

        if (totalShipped.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Göndərilən ümumi miqdar 0-dan böyük olmalıdır");
        }
        stockTransferItemRepository.saveAllAndFlush(items);
    }

    private void processReceiptLines(StockTransferEntity transfer, List<StockTransferItemEntity> items,
                                     Map<String, ReceiveTransferItemRequestDto> receiveMap) {
        for (StockTransferItemEntity item : items) {
            ReceiveTransferItemRequestDto reqItem = extractAndValidateReceiveItem(item, receiveMap);
            if (reqItem.receivedQuantity().compareTo(BigDecimal.ZERO) > 0) {
                storeInventoryService.receiveStock(stockTransferMapper.toTransferInRequest(transfer, item, reqItem));
            }
            item.setReceivedQuantity(reqItem.receivedQuantity());
        }
        stockTransferItemRepository.saveAllAndFlush(items);
    }

    private void releaseTransferReservations(String sourceStoreId, String transferId) {
        List<StockTransferItemEntity> items = stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transferId);
        for (StockTransferItemEntity item : items) {
            storeInventoryService.releaseReservedStock(sourceStoreId, item.getProduct().getId(), item.getRequestedQuantity());
        }
    }

    private StockTransferItemEntity buildValidatedTransferItem(StockTransferEntity transfer, StockTransferItemRequestDto itemReq) {
        ProductEntity product = validateAndFindTransferableProduct(transfer.getTargetStore().getId(), itemReq.productId());
        StoreInventoryEntity sourceInventory = validateSourceStockAvailability(
                transfer.getSourceStore().getId(), product, itemReq.requestedQuantity()
        );
        InventoryBatchEntity batch = resolveAndValidateSourceBatch(
                transfer.getSourceStore().getId(), product.getId(), itemReq.batchId(), itemReq.requestedQuantity()
        );

        BigDecimal effectiveUnitCost = batch != null ? batch.getUnitCost() : sourceInventory.getAverageCost();
        return stockTransferMapper.toNewItem(transfer, product, batch, itemReq.requestedQuantity(), effectiveUnitCost);
    }

    private ProductEntity validateAndFindTransferableProduct(String targetStoreId, String productId) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı: " + productId));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Yalnız ACTIVE statuslu məhsul transfer edilə bilər: " + product.getSku());
        }
        if (!storeProductRepository.existsByStoreIdAndProductId(targetStoreId, product.getId())) {
            throw new BadRequestException("Məhsul qəbul edən mağazanın çeşidinə daxil deyil: " + product.getSku());
        }
        return product;
    }

    private StoreInventoryEntity validateSourceStockAvailability(String sourceStoreId, ProductEntity product,
            BigDecimal requestedQuantity) {
        StoreInventoryEntity sourceInventory = storeInventoryRepository
                .findByStoreIdAndProductId(sourceStoreId, product.getId())
                .orElseThrow(() -> new ConflictException(
                        "Göndərən mağazada bu məhsul üzrə stok yoxdur: " + product.getSku()
                ));

        BigDecimal available = sourceInventory.getQuantityOnHand().subtract(sourceInventory.getReservedQuantity());
        if (available.compareTo(requestedQuantity) < 0) {
            throw new ConflictException(
                    "Göndərən mağazada kifayət qədər sərbəst qalıq yoxdur (" + product.getSku() + "). Mövcud: " + available
            );
        }
        return sourceInventory;
    }

    private InventoryBatchEntity resolveAndValidateSourceBatch(
            String sourceStoreId,
            String productId,
            String batchId,
            BigDecimal requestedQuantity
    ) {
        if (batchId == null || batchId.isBlank()) {
            return null;
        }

        InventoryBatchEntity batch = inventoryBatchRepository.findWithDetailsById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Partiya tapılmadı: " + batchId));

        if (!batch.getStore().getId().equals(sourceStoreId) || !batch.getProduct().getId().equals(productId)) {
            throw new BadRequestException("Partiya göndərən mağaza və ya məhsula aid deyil");
        }
        if (batch.getStatus() != BatchStatus.ACTIVE && batch.getStatus() != BatchStatus.EXPIRING_SOON) {
            throw new ConflictException("Seçilmiş partiya transfer üçün aktiv deyil");
        }
        if (batch.getRemainingQuantity().compareTo(requestedQuantity) < 0) {
            throw new ConflictException("Seçilmiş partiyada kifayət qədər qalıq yoxdur");
        }
        return batch;
    }

    private Map<String, BigDecimal> resolveShippedQuantities(
            List<StockTransferItemEntity> items,
            ShipStockTransferRequestDto request
    ) {
        Map<String, BigDecimal> shippedQtyByItemId = new HashMap<>();
        if (request != null && request.items() != null && !request.items().isEmpty()) {
            for (ShipTransferItemRequestDto reqItem : request.items()) {
                shippedQtyByItemId.put(reqItem.itemId(), reqItem.shippedQuantity());
            }
            return shippedQtyByItemId;
        }

        for (StockTransferItemEntity item : items) {
            shippedQtyByItemId.put(item.getId(), item.getRequestedQuantity());
        }
        return shippedQtyByItemId;
    }

    private BigDecimal extractAndValidateShippedQty(
            StockTransferItemEntity item,
            Map<String, BigDecimal> shippedQtyMap
    ) {
        BigDecimal shippedQty = shippedQtyMap.get(item.getId());
        if (shippedQty == null) {
            throw new BadRequestException("Transfer sətri üçün göndərilən miqdar göstərilməyib: " + item.getId());
        }
        if (shippedQty.compareTo(item.getRequestedQuantity()) > 0) {
            throw new BadRequestException("Göndərilən miqdar tələb olunan miqdardan çox ola bilməz");
        }
        return shippedQty;
    }

    private Map<String, ReceiveTransferItemRequestDto> indexReceiveItemRequests(
            List<ReceiveTransferItemRequestDto> requestItems
    ) {
        Map<String, ReceiveTransferItemRequestDto> receiveMap = new HashMap<>();
        for (ReceiveTransferItemRequestDto reqItem : requestItems) {
            receiveMap.put(reqItem.itemId(), reqItem);
        }
        return receiveMap;
    }

    private ReceiveTransferItemRequestDto extractAndValidateReceiveItem(
            StockTransferItemEntity item,
            Map<String, ReceiveTransferItemRequestDto> receiveMap
    ) {
        ReceiveTransferItemRequestDto reqItem = receiveMap.get(item.getId());
        if (reqItem == null) {
            throw new BadRequestException("Bütün transfer sətirləri üzrə qəbul miqdarı göndərilməlidir: " + item.getId());
        }
        if (reqItem.receivedQuantity().compareTo(item.getShippedQuantity()) > 0) {
            throw new BadRequestException("Qəbul edilən miqdar göndərilən miqdardan çox ola bilməz");
        }
        return reqItem;
    }

    private StockTransferItemEntity findExistingItemByProduct(String transferId, String productId) {
        for (StockTransferItemEntity item : stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transferId)) {
            if (item.getProduct().getId().equals(productId)) {
                return item;
            }
        }
        return null;
    }

    private void ensureMinimumItemsRemain(String transferId) {
        if (stockTransferItemRepository.countByTransferId(transferId) <= 1) {
            throw new BadRequestException("Transfer sənədində ən azı 1 məhsul qalmalıdır");
        }
    }

    private List<StockTransferItemEntity> findNonEmptyTransferItems(String transferId) {
        List<StockTransferItemEntity> items = stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transferId);
        if (items.isEmpty()) {
            throw new BadRequestException("Boş transfer sənədi təsdiqlənə bilməz");
        }
        return items;
    }

    private void validateDistinctStores(String sourceStoreId, String targetStoreId) {
        if (sourceStoreId.equals(targetStoreId)) {
            throw new BadRequestException("Göndərən və qəbul edən mağaza eyni ola bilməz");
        }
    }

    private void validateCancellationReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Ləğv səbəbi boş ola bilməz");
        }
    }

    private String appendCancellationReason(String existingNotes, String reason) {
        if (existingNotes != null && !existingNotes.isBlank()) {
            return existingNotes + " | Ləğv səbəbi: " + reason.trim();
        }
        return "Ləğv səbəbi: " + reason.trim();
    }

    private String generateTransferNumber() {
        return "TRF-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private StockTransferEntity findTransferOrThrow(String transferId) {
        return stockTransferRepository.findWithStoresById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer sənədi tapılmadı: " + transferId));
    }

    private StockTransferEntity findTransferByStatusOrThrow(
            String transferId,
            TransferStatus expectedStatus,
            String errorMessage
    ) {
        StockTransferEntity transfer = findTransferOrThrow(transferId);
        if (transfer.getStatus() != expectedStatus) {
            throw new ConflictException(errorMessage);
        }
        return transfer;
    }

    private StockTransferEntity findCancellableTransferOrThrow(String transferId) {
        StockTransferEntity transfer = findTransferOrThrow(transferId);
        if (transfer.getStatus() != TransferStatus.DRAFT && transfer.getStatus() != TransferStatus.APPROVED) {
            throw new ConflictException("Yalnız DRAFT və ya APPROVED statuslu transfer ləğv edilə bilər");
        }
        return transfer;
    }

    private StockTransferItemEntity findTransferItemOrThrow(String itemId, String transferId) {
        return stockTransferItemRepository.findWithDetailsByIdAndTransferId(itemId, transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer sətri tapılmadı: " + itemId));
    }

    private StoreEntity findActiveStoreOrThrow(String storeId, String roleLabel) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException(roleLabel + " mağaza tapılmadı: " + storeId));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new BadRequestException(roleLabel + " mağaza ACTIVE deyil");
        }
        return store;
    }

    private StockTransferResponseDto mapWithItems(StockTransferEntity transfer) {
        List<StockTransferItemEntity> items = stockTransferItemRepository.findAllByTransferIdOrderByCreatedAtAsc(transfer.getId());
        return stockTransferMapper.mapEntityToResponse(transfer, items);
    }

    private String resolveCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "SYSTEM";
        }
        String name = auth.getName();
        return name.length() <= 36 ? name : name.substring(0, 36);
    }

    private String normalizeSearchPattern(String query) {
        return (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
    }

    private String normalizeNullableId(String id) {
        return (id != null && !id.isBlank()) ? id : null;
    }

    private String trimOrNull(String value) {
        return value != null ? value.trim() : null;
    }
}