package com.retail.ops.supply.service.implement;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import com.retail.ops.inventory.service.StoreInventoryService;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.supply.dto.request.CreateGoodsReceiptRequestDto;
import com.retail.ops.supply.dto.request.GoodsReceiptItemRequestDto;
import com.retail.ops.supply.dto.request.UpdateGoodsReceiptRequestDto;
import com.retail.ops.supply.dto.response.GoodsReceiptResponseDto;
import com.retail.ops.supply.entity.GoodsReceiptEntity;
import com.retail.ops.supply.entity.GoodsReceiptItemEntity;
import com.retail.ops.supply.entity.PurchaseOrderEntity;
import com.retail.ops.supply.entity.PurchaseOrderItemEntity;
import com.retail.ops.supply.mapper.GoodsReceiptMapper;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import com.retail.ops.supply.repository.GoodsReceiptItemRepository;
import com.retail.ops.supply.repository.GoodsReceiptRepository;
import com.retail.ops.supply.repository.PurchaseOrderItemRepository;
import com.retail.ops.supply.repository.PurchaseOrderRepository;
import com.retail.ops.supply.service.GoodsReceiptService;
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
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class GoodsReceiptServiceImpl implements GoodsReceiptService {

    GoodsReceiptRepository goodsReceiptRepository;
    GoodsReceiptItemRepository goodsReceiptItemRepository;
    PurchaseOrderRepository purchaseOrderRepository;
    PurchaseOrderItemRepository purchaseOrderItemRepository;
    StoreInventoryService storeInventoryService;
    GoodsReceiptMapper goodsReceiptMapper;

    @Override
    public Page<GoodsReceiptResponseDto> getGoodsReceipts(
            String orderId,
            String storeId,
            String supplierId,
            GoodsReceiptStatus status,
            String keyword,
            Pageable pageable
    ) {
        Page<GoodsReceiptEntity> page = goodsReceiptRepository.searchGoodsReceipts(
                normalizeNullableId(orderId),
                normalizeNullableId(storeId),
                normalizeNullableId(supplierId),
                status,
                normalizeSearchPattern(keyword),
                pageable
        );
        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        Map<String, List<GoodsReceiptItemEntity>> itemsByReceiptId = groupItemsByReceiptId(page.getContent());
        return page.map(receipt -> goodsReceiptMapper.mapEntityToResponse(
                receipt, itemsByReceiptId.getOrDefault(receipt.getId(), List.of())
        ));
    }

    @Override
    public List<GoodsReceiptResponseDto> getGoodsReceiptsByPurchaseOrder(String orderId) {
        if (!purchaseOrderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Alış sifarişi tapılmadı");
        }

        List<GoodsReceiptEntity> receipts = goodsReceiptRepository.findAllByPurchaseOrderIdOrderByCreatedAtDesc(orderId);
        if (receipts.isEmpty()) {
            return List.of();
        }

        Map<String, List<GoodsReceiptItemEntity>> itemsByReceiptId = groupItemsByReceiptId(receipts);
        return receipts.stream()
                .map(receipt -> goodsReceiptMapper.mapEntityToResponse(
                        receipt, itemsByReceiptId.getOrDefault(receipt.getId(), List.of())
                ))
                .toList();
    }

    @Override
    public GoodsReceiptResponseDto getGoodsReceiptByNumber(String receiptNumber) {
        return goodsReceiptRepository.findWithDetailsByReceiptNumber(receiptNumber.trim().toUpperCase())
                .map(this::mapWithItems)
                .orElseThrow(() -> new ResourceNotFoundException("Mal qəbulu aktı tapılmadı"));
    }

    @Override
    public GoodsReceiptResponseDto getGoodsReceiptById(String receiptId) {
        return mapWithItems(findReceiptOrThrow(receiptId));
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto createGoodsReceipt(CreateGoodsReceiptRequestDto request) {
        PurchaseOrderEntity order = findReceivableOrderOrThrow(request.purchaseOrderId());
        ensureNoDraftReceiptExists(order.getId());
        validateReceivedDate(request.receivedDate());

        GoodsReceiptEntity savedReceipt = goodsReceiptRepository.saveAndFlush(
                goodsReceiptMapper.toNewGoodsReceipt(
                        order,
                        generateReceiptNumber(),
                        trimOrNull(request.supplierInvoiceNumber()),
                        request.receivedDate(),
                        GoodsReceiptStatus.DRAFT,
                        BigDecimal.ZERO,
                        trimOrNull(request.notes())
                )
        );

        List<GoodsReceiptItemEntity> savedItems = createReceiptItems(savedReceipt, order.getId(), request.items());
        recalculateAndPersistTotal(savedReceipt, savedItems);

        return goodsReceiptMapper.mapEntityToResponse(savedReceipt, savedItems);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto updateGoodsReceipt(String receiptId, UpdateGoodsReceiptRequestDto request) {
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);
        validateReceivedDate(request.receivedDate());

        List<GoodsReceiptItemEntity> items = goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        items.forEach(item -> validateDates(
                item.getProduct(), item.getManufactureDate(), item.getExpiryDate(), request.receivedDate()
        ));

        goodsReceiptMapper.updateEntityFromRequest(request, receipt);
        receipt.setSupplierInvoiceNumber(trimOrNull(request.supplierInvoiceNumber()));
        receipt.setNotes(trimOrNull(request.notes()));

        return goodsReceiptMapper.mapEntityToResponse(goodsReceiptRepository.saveAndFlush(receipt), items);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto addGoodsReceiptItem(String receiptId, GoodsReceiptItemRequestDto request) {
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);
        PurchaseOrderItemEntity poItem = findOrderItemBelongingToOrderOrThrow(
                request.purchaseOrderItemId(), receipt.getPurchaseOrder().getId()
        );

        List<GoodsReceiptItemEntity> existingItems =
                goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        validateDraftCumulativeQuantity(poItem, existingItems, null, request.receivedQuantity());

        goodsReceiptItemRepository.saveAndFlush(buildValidatedReceiptItem(receipt, poItem, request));

        List<GoodsReceiptItemEntity> updatedItems =
                goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        recalculateAndPersistTotal(receipt, updatedItems);

        return goodsReceiptMapper.mapEntityToResponse(receipt, updatedItems);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto updateGoodsReceiptItem(
            String receiptId,
            String itemId,
            GoodsReceiptItemRequestDto request
    ) {
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);
        GoodsReceiptItemEntity item = findReceiptItemOrThrow(itemId, receiptId);
        if (!item.getPurchaseOrderItem().getId().equals(request.purchaseOrderItemId())) {
            throw new BadRequestException("Qəbul sətrinin bağlı olduğu sifariş sətri dəyişdirilə bilməz");
        }

        List<GoodsReceiptItemEntity> existingItems =
                goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        validateDraftCumulativeQuantity(item.getPurchaseOrderItem(), existingItems, itemId, request.receivedQuantity());

        applyReceiptItemUpdates(
                item,
                request,
                resolveAndValidateDates(item.getProduct(), request.manufactureDate(), request.expiryDate(), receipt.getReceivedDate())
        );
        goodsReceiptItemRepository.saveAndFlush(item);

        List<GoodsReceiptItemEntity> updatedItems =
                goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        recalculateAndPersistTotal(receipt, updatedItems);

        return goodsReceiptMapper.mapEntityToResponse(receipt, updatedItems);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto removeGoodsReceiptItem(String receiptId, String itemId) {
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);
        GoodsReceiptItemEntity item = findReceiptItemOrThrow(itemId, receiptId);
        ensureMinimumItemsRemain(receiptId);

        goodsReceiptItemRepository.delete(item);
        goodsReceiptItemRepository.flush();

        List<GoodsReceiptItemEntity> remainingItems =
                goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        recalculateAndPersistTotal(receipt, remainingItems);

        return goodsReceiptMapper.mapEntityToResponse(receipt, remainingItems);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto completeGoodsReceipt(String receiptId) {
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);
        PurchaseOrderEntity order = findReceivableOrderOrThrow(receipt.getPurchaseOrder().getId());
        List<GoodsReceiptItemEntity> receiptItems = findNonEmptyReceiptItemsOrThrow(receiptId);

        postReceiptToInventoryAndOrder(receipt, order, receiptItems);

        receipt.setStatus(GoodsReceiptStatus.COMPLETED);
        receipt.setCompletedAt(Instant.now());
        receipt.setCompletedBy(resolveCurrentUserId());

        return goodsReceiptMapper.mapEntityToResponse(goodsReceiptRepository.saveAndFlush(receipt), receiptItems);
    }

    @Override
    @Transactional
    public GoodsReceiptResponseDto cancelGoodsReceipt(String receiptId, String reason) {
        validateCancellationReason(reason);
        GoodsReceiptEntity receipt = findDraftReceiptOrThrow(receiptId);

        receipt.setNotes(appendCancellationReason(receipt.getNotes(), reason));
        receipt.setStatus(GoodsReceiptStatus.CANCELLED);

        return mapWithItems(goodsReceiptRepository.saveAndFlush(receipt));
    }

    private List<GoodsReceiptItemEntity> createReceiptItems(
            GoodsReceiptEntity receipt,
            String purchaseOrderId,
            List<GoodsReceiptItemRequestDto> itemRequests
    ) {
        Map<String, PurchaseOrderItemEntity> poItemsById = indexOrderItemsById(purchaseOrderId);
        Map<String, BigDecimal> incomingByPoItem = new HashMap<>();

        return goodsReceiptItemRepository.saveAllAndFlush(
                itemRequests.stream().map(itemReq -> {
                    PurchaseOrderItemEntity poItem = poItemsById.get(itemReq.purchaseOrderItemId());
                    if (poItem == null) {
                        throw new BadRequestException("Alış sifarişi sətri bu sifarişə aid deyil");
                    }
                    BigDecimal cumulativeIncoming = incomingByPoItem.merge(
                            poItem.getId(), itemReq.receivedQuantity(), BigDecimal::add
                    );
                    validateOpenQuantity(poItem, cumulativeIncoming);
                    return buildValidatedReceiptItem(receipt, poItem, itemReq);
                }).toList()
        );
    }

    private void postReceiptToInventoryAndOrder(
            GoodsReceiptEntity receipt,
            PurchaseOrderEntity order,
            List<GoodsReceiptItemEntity> receiptItems
    ) {
        Map<String, PurchaseOrderItemEntity> poItemsById = indexOrderItemsById(order.getId());
        Map<String, BigDecimal> receivedAdditions = new HashMap<>();

        for (GoodsReceiptItemEntity item : receiptItems) {
            PurchaseOrderItemEntity poItem = poItemsById.get(item.getPurchaseOrderItem().getId());
            if (poItem == null) {
                throw new ConflictException("Alış sifarişi sətri tapılmadı");
            }
            BigDecimal cumulativeIncoming = receivedAdditions.merge(
                    poItem.getId(), item.getReceivedQuantity(), BigDecimal::add
            );
            validateOpenQuantity(poItem, cumulativeIncoming);

            storeInventoryService.receiveStock(goodsReceiptMapper.toReceiveStockRequest(
                    receipt,
                    item,
                    StockMovementType.SUPPLY_RECEIPT,
                    StockReferenceType.GOODS_RECEIPT,
                    "Mal qəbulu: " + receipt.getReceiptNumber() + " (PO: " + order.getOrderNumber() + ")"
            ));
        }

        updatePurchaseOrderProgress(order, poItemsById, receivedAdditions);
    }

    private void updatePurchaseOrderProgress(
            PurchaseOrderEntity order,
            Map<String, PurchaseOrderItemEntity> poItemsById,
            Map<String, BigDecimal> receivedAdditions
    ) {
        receivedAdditions.forEach((poItemId, addedQty) -> {
            PurchaseOrderItemEntity poItem = poItemsById.get(poItemId);
            poItem.setReceivedQuantity(poItem.getReceivedQuantity().add(addedQty));
        });
        purchaseOrderItemRepository.saveAllAndFlush(poItemsById.values());

        boolean fullyReceived = poItemsById.values().stream()
                .allMatch(poItem -> poItem.getReceivedQuantity().compareTo(poItem.getOrderedQuantity()) >= 0);
        order.setStatus(fullyReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        purchaseOrderRepository.saveAndFlush(order);
    }

    private GoodsReceiptItemEntity buildValidatedReceiptItem(
            GoodsReceiptEntity receipt,
            PurchaseOrderItemEntity poItem,
            GoodsReceiptItemRequestDto request
    ) {
        ProductEntity product = poItem.getProduct();
        validateReceivableProduct(product);
        String normalizedBatch = normalizeBatchNumber(request.batchNumber());
        LocalDate effectiveExpiry = resolveAndValidateDates(
                product, request.manufactureDate(), request.expiryDate(), receipt.getReceivedDate()
        );
        BigDecimal lineTotal = calculateLineTotal(request.receivedQuantity(), request.unitCost());

        return goodsReceiptMapper.toNewGoodsReceiptItem(
                receipt, poItem, request, normalizedBatch, effectiveExpiry, lineTotal
        );
    }

    private void applyReceiptItemUpdates(
            GoodsReceiptItemEntity item,
            GoodsReceiptItemRequestDto request,
            LocalDate effectiveExpiry
    ) {
        validateReceivableProduct(item.getProduct());
        item.setBatchNumber(normalizeBatchNumber(request.batchNumber()));
        item.setManufactureDate(request.manufactureDate());
        item.setExpiryDate(effectiveExpiry);
        item.setReceivedQuantity(request.receivedQuantity());
        item.setUnitCost(request.unitCost());
        item.setLineTotal(calculateLineTotal(request.receivedQuantity(), request.unitCost()));
    }

    private void validateReceivableProduct(ProductEntity product) {
        if (product.getStatus() == ProductStatus.DISCONTINUED) {
            throw new ConflictException("DISCONTINUED statuslu məhsul anbara qəbul edilə bilməz");
        }
    }

    private LocalDate resolveAndValidateDates(
            ProductEntity product,
            LocalDate manufactureDate,
            LocalDate expiryDate,
            LocalDate receivedDate
    ) {
        LocalDate effectiveExpiry = (expiryDate == null && manufactureDate != null && product.getShelfLifeDays() != null)
                ? manufactureDate.plusDays(product.getShelfLifeDays())
                : expiryDate;

        validateDates(product, manufactureDate, effectiveExpiry, receivedDate);
        return effectiveExpiry;
    }

    private void validateDates(
            ProductEntity product,
            LocalDate manufactureDate,
            LocalDate expiryDate,
            LocalDate receivedDate
    ) {
        if (manufactureDate != null && manufactureDate.isAfter(receivedDate)) {
            throw new BadRequestException("İstehsal tarixi mal qəbulu tarixindən sonra ola bilməz");
        }
        if (manufactureDate != null && expiryDate != null && expiryDate.isBefore(manufactureDate)) {
            throw new BadRequestException("Son istifadə tarixi istehsal tarixindən əvvəl ola bilməz");
        }
        if (expiryDate != null && (!expiryDate.isAfter(receivedDate) || !expiryDate.isAfter(LocalDate.now()))) {
            throw new BadRequestException("Son istifadə tarixi keçmiş və ya qəbul tarixindən əvvəl ola bilməz");
        }
        if ((product.getStorageCondition() == StorageCondition.CHILLED
                || product.getStorageCondition() == StorageCondition.FROZEN) && expiryDate == null) {
            throw new BadRequestException("Soyudulmuş və dondurulmuş məhsullar üçün son istifadə tarixi mütləqdir");
        }
    }

    private void validateDraftCumulativeQuantity(
            PurchaseOrderItemEntity poItem,
            List<GoodsReceiptItemEntity> items,
            String excludeItemId,
            BigDecimal incomingQty
    ) {
        BigDecimal otherRowsQty = items.stream()
                .filter(i -> excludeItemId == null || !i.getId().equals(excludeItemId))
                .filter(i -> i.getPurchaseOrderItem().getId().equals(poItem.getId()))
                .map(GoodsReceiptItemEntity::getReceivedQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        validateOpenQuantity(poItem, otherRowsQty.add(incomingQty));
    }

    private void validateOpenQuantity(PurchaseOrderItemEntity poItem, BigDecimal totalIncoming) {
        BigDecimal openRemaining = poItem.getOrderedQuantity().subtract(poItem.getReceivedQuantity());
        if (totalIncoming.compareTo(openRemaining) > 0) {
            throw new ConflictException("Qəbul edilən miqdar sifarişdə qalan açıq miqdarı aşır");
        }
    }

    private void recalculateAndPersistTotal(GoodsReceiptEntity receipt, List<GoodsReceiptItemEntity> items) {
        BigDecimal total = items.stream()
                .map(GoodsReceiptItemEntity::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(new BigDecimal("99999.99")) > 0) {
            throw new BadRequestException("Mal qəbulu aktının ümumi məbləği icazə verilən maksimum həddi aşır");
        }
        receipt.setTotalAmount(total);
        goodsReceiptRepository.saveAndFlush(receipt);
    }

    private BigDecimal calculateLineTotal(BigDecimal quantity, BigDecimal unitCost) {
        BigDecimal lineTotal = quantity.multiply(unitCost).setScale(2, RoundingMode.HALF_UP);
        if (lineTotal.compareTo(new BigDecimal("99999.99")) > 0) {
            throw new BadRequestException("Sətir məbləği icazə verilən maksimum həddi aşır");
        }
        return lineTotal;
    }

    private void validateReceivedDate(LocalDate receivedDate) {
        if (receivedDate.isAfter(LocalDate.now())) {
            throw new BadRequestException("Mal qəbulu tarixi gələcək tarix ola bilməz");
        }
    }

    private void validateCancellationReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Ləğv səbəbi boş ola bilməz");
        }
    }

    private void ensureNoDraftReceiptExists(String purchaseOrderId) {
        if (goodsReceiptRepository.existsByPurchaseOrderIdAndStatus(purchaseOrderId, GoodsReceiptStatus.DRAFT)) {
            throw new ConflictException("Bu alış sifarişi üzrə artıq tamamlanmamış (DRAFT) mal qəbulu aktı mövcuddur");
        }
    }

    private void ensureMinimumItemsRemain(String receiptId) {
        if (goodsReceiptItemRepository.countByGoodsReceiptId(receiptId) <= 1) {
            throw new BadRequestException("Mal qəbulu aktında ən azı 1 məhsul sətri qalmalıdır");
        }
    }

    private Map<String, PurchaseOrderItemEntity> indexOrderItemsById(String purchaseOrderId) {
        return purchaseOrderItemRepository.findAllByPurchaseOrderIdOrderByCreatedAtAsc(purchaseOrderId)
                .stream()
                .collect(Collectors.toMap(PurchaseOrderItemEntity::getId, Function.identity()));
    }

    private Map<String, List<GoodsReceiptItemEntity>> groupItemsByReceiptId(List<GoodsReceiptEntity> receipts) {
        return goodsReceiptItemRepository
                .findAllByGoodsReceiptIdInOrderByCreatedAtAsc(receipts.stream().map(GoodsReceiptEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(item -> item.getGoodsReceipt().getId()));
    }

    private PurchaseOrderEntity findReceivableOrderOrThrow(String purchaseOrderId) {
        PurchaseOrderEntity order = purchaseOrderRepository.findWithDetailsById(purchaseOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Alış sifarişi tapılmadı"));

        if (order.getStatus() != PurchaseOrderStatus.ORDERED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new ConflictException("Yalnız ORDERED və ya PARTIALLY_RECEIVED statuslu sifariş üzrə mal qəbulu edilə bilər");
        }
        if (order.getStore().getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız ACTIVE statuslu mağazaya mal qəbulu edilə bilər");
        }
        return order;
    }

    private GoodsReceiptEntity findReceiptOrThrow(String receiptId) {
        return goodsReceiptRepository.findWithDetailsById(receiptId)
                .orElseThrow(() -> new ResourceNotFoundException("Mal qəbulu aktı tapılmadı"));
    }

    private GoodsReceiptEntity findDraftReceiptOrThrow(String receiptId) {
        GoodsReceiptEntity receipt = findReceiptOrThrow(receiptId);
        if (receipt.getStatus() != GoodsReceiptStatus.DRAFT) {
            throw new ConflictException("Bu əməliyyat yalnız DRAFT statuslu mal qəbulu aktı üçün icazəlidir");
        }
        return receipt;
    }

    private PurchaseOrderItemEntity findOrderItemBelongingToOrderOrThrow(String poItemId, String purchaseOrderId) {
        return purchaseOrderItemRepository.findWithProductByIdAndPurchaseOrderId(poItemId, purchaseOrderId)
                .orElseThrow(() -> new BadRequestException("Alış sifarişi sətri bu sifarişə aid deyil"));
    }

    private GoodsReceiptItemEntity findReceiptItemOrThrow(String itemId, String receiptId) {
        return goodsReceiptItemRepository.findWithDetailsByIdAndGoodsReceiptId(itemId, receiptId)
                .orElseThrow(() -> new ResourceNotFoundException("Mal qəbulu sətri tapılmadı"));
    }

    private List<GoodsReceiptItemEntity> findNonEmptyReceiptItemsOrThrow(String receiptId) {
        List<GoodsReceiptItemEntity> items = goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receiptId);
        if (items.isEmpty()) {
            throw new BadRequestException("Boş mal qəbulu aktı təsdiqlənə bilməz");
        }
        return items;
    }

    private GoodsReceiptResponseDto mapWithItems(GoodsReceiptEntity receipt) {
        return goodsReceiptMapper.mapEntityToResponse(
                receipt, goodsReceiptItemRepository.findAllByGoodsReceiptIdOrderByCreatedAtAsc(receipt.getId())
        );
    }

    private String appendCancellationReason(String existingNotes, String reason) {
        return (existingNotes != null && !existingNotes.isBlank())
                ? existingNotes + " | Ləğv səbəbi: " + reason.trim()
                : "Ləğv səbəbi: " + reason.trim();
    }

    private String generateReceiptNumber() {
        return "GRN-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String resolveCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "SYSTEM";
        }
        return auth.getName().length() <= 36 ? auth.getName() : auth.getName().substring(0, 36);
    }

    private String normalizeBatchNumber(String batchNumber) {
        if (batchNumber == null || batchNumber.isBlank()) {
            return null;
        }
        String normalized = batchNumber.trim().toUpperCase();
        if (normalized.length() > 60) {
            throw new BadRequestException("Partiya nömrəsi maksimum 60 simvol ola bilər");
        }
        return normalized;
    }

    private String normalizeSearchPattern(String keyword) {
        return (keyword != null && !keyword.isBlank()) ? "%" + keyword.trim().toLowerCase() + "%" : null;
    }

    private String normalizeNullableId(String id) {
        return (id != null && !id.isBlank()) ? id : null;
    }

    private String trimOrNull(String value) {
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }

}