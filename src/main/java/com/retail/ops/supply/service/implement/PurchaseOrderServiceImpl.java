package com.retail.ops.supply.service.implement;

import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceAlreadyExistsException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.staff.repository.StoreRepository;
import com.retail.ops.supply.dto.request.CreatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.request.PurchaseOrderItemRequestDto;
import com.retail.ops.supply.dto.request.UpdatePurchaseOrderRequestDto;
import com.retail.ops.supply.dto.response.PurchaseOrderResponseDto;
import com.retail.ops.supply.entity.PurchaseOrderEntity;
import com.retail.ops.supply.entity.PurchaseOrderItemEntity;
import com.retail.ops.supply.entity.SupplierEntity;
import com.retail.ops.supply.mapper.PurchaseOrderMapper;
import com.retail.ops.supply.model.GoodsReceiptStatus;
import com.retail.ops.supply.model.PurchaseOrderStatus;
import com.retail.ops.supply.model.SupplierStatus;
import com.retail.ops.supply.repository.GoodsReceiptRepository;
import com.retail.ops.supply.repository.PurchaseOrderItemRepository;
import com.retail.ops.supply.repository.PurchaseOrderRepository;
import com.retail.ops.supply.repository.SupplierRepository;
import com.retail.ops.supply.service.PurchaseOrderService;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PurchaseOrderServiceImpl implements PurchaseOrderService {
    PurchaseOrderRepository purchaseOrderRepository;
    PurchaseOrderItemRepository purchaseOrderItemRepository;
    GoodsReceiptRepository goodsReceiptRepository;
    SupplierRepository supplierRepository;
    StoreRepository storeRepository;
    ProductRepository productRepository;
    StoreProductRepository storeProductRepository;
    PurchaseOrderMapper purchaseOrderMapper;

    @Override
    public Page<PurchaseOrderResponseDto> getPurchaseOrders(String supplierId, String storeId, PurchaseOrderStatus status,
            String keyword, Pageable pageable) {
        Page<PurchaseOrderEntity> page = purchaseOrderRepository.searchPurchaseOrders(normalizeNullableId(supplierId),
                normalizeNullableId(storeId), status, normalizeSearchPattern(keyword), pageable);

        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        Map<String, List<PurchaseOrderItemEntity>> itemsByOrderId = purchaseOrderItemRepository
                .findAllByPurchaseOrderIdInOrderByCreatedAtAsc(page.getContent().stream().map(PurchaseOrderEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(item -> item.getPurchaseOrder().getId()));

        return page.map(order -> purchaseOrderMapper.mapEntityToResponse(
                order, itemsByOrderId.getOrDefault(order.getId(), List.of())
        ));
    }

    @Override
    public PurchaseOrderResponseDto getPurchaseOrderByNumber(String orderNumber) {
        return purchaseOrderRepository.findWithDetailsByOrderNumber(orderNumber.trim().toUpperCase())
                .map(this::mapWithItems)
                .orElseThrow(() -> new ResourceNotFoundException("Alış sifarişi tapılmadı"));
    }

    @Override
    public PurchaseOrderResponseDto getPurchaseOrderById(String orderId) {
        return mapWithItems(findOrderOrThrow(orderId));
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto createPurchaseOrder(CreatePurchaseOrderRequestDto request) {
        SupplierEntity supplier = findActiveSupplierOrThrow(request.supplierId());
        StoreEntity store = findActiveStoreOrThrow(request.storeId());
        LocalDate expectedDelivery = resolveExpectedDeliveryDate(request.expectedDeliveryDate(), supplier.getLeadTimeDays());
        validateNoDuplicateProducts(request.items());

        PurchaseOrderEntity savedOrder = purchaseOrderRepository.saveAndFlush(
                purchaseOrderMapper.toNewPurchaseOrder(supplier, store, generateOrderNumber(), expectedDelivery,
                        PurchaseOrderStatus.DRAFT, BigDecimal.ZERO, trimOrNull(request.notes()))
        );

        List<PurchaseOrderItemEntity> savedItems = createOrderItems(savedOrder, request.items());
        recalculateAndPersistTotal(savedOrder, savedItems);

        return purchaseOrderMapper.mapEntityToResponse(savedOrder, savedItems);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto updatePurchaseOrder(String orderId, UpdatePurchaseOrderRequestDto request) {
        PurchaseOrderEntity order = findDraftOrderOrThrow(orderId);
        if (request.expectedDeliveryDate() != null) {
            validateNotPastDate(request.expectedDeliveryDate(), "Gözlənilən çatdırılma tarixi");
        }

        purchaseOrderMapper.updateEntityFromRequest(request, order);
        if (request.notes() != null) {
            order.setNotes(trimOrNull(request.notes()));
        }
        return mapWithItems(purchaseOrderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto addPurchaseOrderItem(String orderId, PurchaseOrderItemRequestDto request) {
        PurchaseOrderEntity order = findDraftOrderOrThrow(orderId);

        if (purchaseOrderItemRepository.existsByPurchaseOrderIdAndProductId(orderId, request.productId())) {
            throw new ResourceAlreadyExistsException("Bu məhsul artıq alış sifarişində mövcuddur");
        }

        purchaseOrderItemRepository.saveAndFlush(buildValidatedOrderItem(order, request));
        List<PurchaseOrderItemEntity> items = purchaseOrderItemRepository.findAllByPurchaseOrderIdOrderByCreatedAtAsc(orderId);
        recalculateAndPersistTotal(order, items);

        return purchaseOrderMapper.mapEntityToResponse(order, items);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto updatePurchaseOrderItem(
            String orderId,
            String itemId,
            PurchaseOrderItemRequestDto request
    ) {
        PurchaseOrderEntity order = findDraftOrderOrThrow(orderId);
        PurchaseOrderItemEntity item = findOrderItemOrThrow(itemId, orderId);
        if (!item.getProduct().getId().equals(request.productId())) {
            throw new BadRequestException("Sifariş sətrində məhsul dəyişdirilə bilməz");
        }

        item.setOrderedQuantity(request.orderedQuantity());
        item.setUnitPrice(request.unitPrice());
        item.setLineTotal(calculateLineTotal(request.orderedQuantity(), request.unitPrice()));
        purchaseOrderItemRepository.saveAndFlush(item);

        List<PurchaseOrderItemEntity> items =
                purchaseOrderItemRepository.findAllByPurchaseOrderIdOrderByCreatedAtAsc(orderId);
        recalculateAndPersistTotal(order, items);

        return purchaseOrderMapper.mapEntityToResponse(order, items);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto removePurchaseOrderItem(String orderId, String itemId) {
        PurchaseOrderEntity order = findDraftOrderOrThrow(orderId);
        PurchaseOrderItemEntity item = findOrderItemOrThrow(itemId, orderId);
        ensureMinimumItemsRemain(orderId);

        purchaseOrderItemRepository.delete(item);
        purchaseOrderItemRepository.flush();

        List<PurchaseOrderItemEntity> remainingItems =
                purchaseOrderItemRepository.findAllByPurchaseOrderIdOrderByCreatedAtAsc(orderId);
        recalculateAndPersistTotal(order, remainingItems);

        return purchaseOrderMapper.mapEntityToResponse(order, remainingItems);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto approvePurchaseOrder(String orderId) {
        PurchaseOrderEntity order = findDraftOrderOrThrow(orderId);
        findActiveSupplierOrThrow(order.getSupplier().getId());
        findActiveStoreOrThrow(order.getStore().getId());
        ensureOrderHasItems(orderId);

        order.setStatus(PurchaseOrderStatus.APPROVED);
        order.setApprovedAt(Instant.now());
        order.setApprovedBy(resolveCurrentUserId());
        return mapWithItems(purchaseOrderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto markAsOrdered(String orderId) {
        PurchaseOrderEntity order = findOrderOrThrow(orderId);
        if (order.getStatus() != PurchaseOrderStatus.APPROVED) {
            throw new ConflictException("Yalnız APPROVED statuslu sifariş tədarükçüyə göndərilə bilər");
        }
        findActiveSupplierOrThrow(order.getSupplier().getId());
        findActiveStoreOrThrow(order.getStore().getId());

        order.setStatus(PurchaseOrderStatus.ORDERED);
        order.setOrderedAt(Instant.now());
        order.setOrderedBy(resolveCurrentUserId());
        return mapWithItems(purchaseOrderRepository.saveAndFlush(order));
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto cancelPurchaseOrder(String orderId, String reason) {
        validateCancellationReason(reason);
        PurchaseOrderEntity order = findCancellableOrderOrThrow(orderId);
        ensureNoActiveOrCompletedReceiptsExist(orderId);

        order.setNotes(appendCancellationReason(order.getNotes(), reason));
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        return mapWithItems(purchaseOrderRepository.saveAndFlush(order));
    }

    private List<PurchaseOrderItemEntity> createOrderItems(
            PurchaseOrderEntity order,
            List<PurchaseOrderItemRequestDto> itemRequests
    ) {
        return purchaseOrderItemRepository.saveAllAndFlush(
                itemRequests.stream().map(itemReq -> buildValidatedOrderItem(order, itemReq)).toList()
        );
    }

    private PurchaseOrderItemEntity buildValidatedOrderItem(
            PurchaseOrderEntity order,
            PurchaseOrderItemRequestDto request
    ) {
        ProductEntity product = findOrderableProductOrThrow(order.getStore().getId(), request.productId());
        return purchaseOrderMapper.toNewPurchaseOrderItem(order, product, request, BigDecimal.ZERO,
                calculateLineTotal(request.orderedQuantity(), request.unitPrice())
        );
    }

    private void recalculateAndPersistTotal(PurchaseOrderEntity order, List<PurchaseOrderItemEntity> items) {
        BigDecimal total = items.stream()
                .map(PurchaseOrderItemEntity::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(new BigDecimal("99999.99")) > 0) {
            throw new BadRequestException("Sifarişin ümumi məbləği icazə verilən maksimum həddi aşır");
        }
        order.setTotalAmount(total);
        purchaseOrderRepository.saveAndFlush(order);
    }

    private BigDecimal calculateLineTotal(BigDecimal quantity, BigDecimal unitPrice) {
        BigDecimal lineTotal = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
        if (lineTotal.compareTo(new BigDecimal("99999.99")) > 0) {
            throw new BadRequestException("Sətir məbləği icazə verilən maksimum həddi aşır");
        }
        return lineTotal;
    }

    private LocalDate resolveExpectedDeliveryDate(LocalDate requestedDate, int leadTimeDays) {
        if (requestedDate != null) {
            validateNotPastDate(requestedDate, "Gözlənilən çatdırılma tarixi");
            return requestedDate;
        }
        return LocalDate.now().plusDays(Math.max(leadTimeDays, 1));
    }

    private void validateNotPastDate(LocalDate date, String fieldLabel) {
        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException(fieldLabel + " keçmiş tarix ola bilməz");
        }
    }

    private void validateNoDuplicateProducts(List<PurchaseOrderItemRequestDto> items) {
        Set<String> seenProductIds = new HashSet<>();
        for (PurchaseOrderItemRequestDto item : items) {
            if (!seenProductIds.add(item.productId())) {
                throw new BadRequestException("Alış sifarişində təkrarlanan məhsul var: " + item.productId());
            }
        }
    }

    private void validateCancellationReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Ləğv səbəbi boş ola bilməz");
        }
    }

    private void ensureNoActiveOrCompletedReceiptsExist(String orderId) {
        if (goodsReceiptRepository.existsByPurchaseOrderIdAndStatusNot(orderId, GoodsReceiptStatus.CANCELLED)) {
            throw new ConflictException("Aktiv və ya tamamlanmış mal qəbulu aktı olan sifariş ləğv edilə bilməz");
        }
    }

    private void ensureMinimumItemsRemain(String orderId) {
        if (purchaseOrderItemRepository.countByPurchaseOrderId(orderId) <= 1) {
            throw new BadRequestException("Alış sifarişində ən azı 1 məhsul sətri qalmalıdır");
        }
    }

    private void ensureOrderHasItems(String orderId) {
        if (purchaseOrderItemRepository.countByPurchaseOrderId(orderId) == 0) {
            throw new BadRequestException("Boş alış sifarişi təsdiqlənə bilməz");
        }
    }

    private SupplierEntity findActiveSupplierOrThrow(String supplierId) {
        SupplierEntity supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tədarükçü tapılmadı"));
        if (supplier.getStatus() != SupplierStatus.ACTIVE) {
            throw new ConflictException("Yalnız ACTIVE statuslu tədarükçü üçün əməliyyat icra edilə bilər");
        }
        return supplier;
    }

    private StoreEntity findActiveStoreOrThrow(String storeId) {
        StoreEntity store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı: " + storeId));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ConflictException("Yalnız ACTIVE statuslu mağaza üçün əməliyyat icra edilə bilər");
        }
        return store;
    }

    private ProductEntity findOrderableProductOrThrow(String storeId, String productId) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BadRequestException("Yalnız ACTIVE statuslu məhsul sifariş edilə bilər");
        }
        if (!storeProductRepository.existsByStoreIdAndProductId(storeId, product.getId())) {
            throw new BadRequestException("Məhsul bu mağazanın çeşid matrisinə daxil deyil");
        }
        return product;
    }

    private PurchaseOrderEntity findOrderOrThrow(String orderId) {
        return purchaseOrderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Alış sifarişi tapılmadı"));
    }

    private PurchaseOrderEntity findDraftOrderOrThrow(String orderId) {
        PurchaseOrderEntity order = findOrderOrThrow(orderId);
        if (order.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new ConflictException("Bu əməliyyat yalnız DRAFT statuslu alış sifarişi üçün icazəlidir");
        }
        return order;
    }

    private PurchaseOrderEntity findCancellableOrderOrThrow(String orderId) {
        PurchaseOrderEntity order = findOrderOrThrow(orderId);
        if (order.getStatus() != PurchaseOrderStatus.DRAFT
                && order.getStatus() != PurchaseOrderStatus.APPROVED
                && order.getStatus() != PurchaseOrderStatus.ORDERED) {
            throw new ConflictException("Yalnız DRAFT, APPROVED və ya ORDERED statuslu sifariş ləğv edilə bilər");
        }
        return order;
    }

    private PurchaseOrderItemEntity findOrderItemOrThrow(String itemId, String orderId) {
        return purchaseOrderItemRepository.findWithProductByIdAndPurchaseOrderId(itemId, orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Alış sifarişi sətri tapılmadı"));
    }

    private PurchaseOrderResponseDto mapWithItems(PurchaseOrderEntity order) {
        return purchaseOrderMapper.mapEntityToResponse(
                order, purchaseOrderItemRepository.findAllByPurchaseOrderIdOrderByCreatedAtAsc(order.getId())
        );
    }

    private String appendCancellationReason(String existingNotes, String reason) {
        return (existingNotes != null && !existingNotes.isBlank())
                ? existingNotes + " | Ləğv səbəbi: " + reason.trim()
                : "Ləğv səbəbi: " + reason.trim();
    }

    private String generateOrderNumber() {
        return "PO-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String resolveCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "SYSTEM";
        }
        return auth.getName().length() <= 36 ? auth.getName() : auth.getName().substring(0, 36);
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