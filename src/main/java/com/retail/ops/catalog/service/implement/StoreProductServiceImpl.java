package com.retail.ops.catalog.service.implement;

import com.retail.ops.catalog.dto.request.AssignStoreProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateStoreProductRequestDto;
import com.retail.ops.catalog.dto.response.StoreProductResponseDto;
import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.entity.StoreProductEntity;
import com.retail.ops.catalog.mapper.StoreProductMapper;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.repository.ProductBarcodeRepository;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.catalog.service.StoreProductService;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceAlreadyExistsException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import com.retail.ops.staff.entity.StoreEntity;
import com.retail.ops.staff.model.StoreStatus;
import com.retail.ops.staff.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StoreProductServiceImpl implements StoreProductService {
    StoreProductRepository storeProductRepository;
    StoreRepository storeRepository;
    ProductRepository productRepository;
    ProductBarcodeRepository productBarcodeRepository;
    StoreProductMapper storeProductMapper;

    @Override
    public Page<StoreProductResponseDto> getStoreProducts(String storeId, String keyword, String categoryId, StoreProductStatus status, Pageable pageable) {
        if (!storeRepository.existsById(storeId)) {
            throw new ResourceNotFoundException("Mağaza tapılmadı");
        }

        String pattern = (!Objects.isNull(keyword) && !keyword.isBlank()) ? "%" + keyword.trim().toLowerCase() + "%" : null;
        String categoryFilter = (categoryId != null && !categoryId.isBlank()) ? categoryId : null;

        return storeProductRepository.searchStoreProducts(storeId, pattern, categoryFilter, status, pageable)
                .map(storeProductMapper::mapEntityToResponse);
    }

    @Override
    public StoreProductResponseDto getStoreProductById(String storeProductId) {
        StoreProductEntity storeProduct = storeProductRepository.findWithDetailsById(storeProductId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza çeşid qeydi tapılmadı"));

        return storeProductMapper.mapEntityToResponse(storeProduct);
    }

    @Override
    public StoreProductResponseDto getStoreProductByStoreAndProduct(String storeId, String productId) {
        StoreProductEntity storeProduct = storeProductRepository.findByStoreIdAndProductId(storeId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Bu məhsul göstərilən mağazanın çeşidinə daxil deyil"));

        return storeProductMapper.mapEntityToResponse(storeProduct);
    }

    @Override
    public StoreProductResponseDto getStoreProductByBarcode(String storeId, String barcode) {
        ProductBarcodeEntity barcodeEntity = productBarcodeRepository.findByBarcode(barcode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Barkod tapılmadı"));

        StoreProductEntity storeProduct = storeProductRepository
                .findByStoreIdAndProductId(storeId, barcodeEntity.getProduct().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Bu məhsul göstərilən mağazanın çeşidinə daxil deyil"));

        if (!storeProduct.getStore().getStatus().equals(StoreStatus.ACTIVE)) {
            throw new ConflictException("Mağaza aktiv deyil");
        }

        if (!storeProduct.getProduct().getStatus().equals(ProductStatus.ACTIVE)) {
            throw new ConflictException("Məhsul mərkəzi kataloqda aktiv deyil");
        }

        if (storeProduct.getStatus().equals(StoreProductStatus.DELISTED)) {
            throw new ConflictException("Məhsul bu mağazada satışdan çıxarılıb");
        }

        return storeProductMapper.mapEntityToResponse(storeProduct);
    }

    @Override
    @Transactional
    public StoreProductResponseDto assignProductToStore(AssignStoreProductRequestDto request) {
        StoreEntity storeEntity = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza tapılmadı"));

        if (!storeEntity.getStatus().equals(StoreStatus.ACTIVE)) {
            throw new BadRequestException("Yalnız ACTIVE statuslu mağazaya çeşid əlavə edilə bilər");
        }

        ProductEntity product = productRepository.findWithCategoryById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));

        if (!product.getStatus().equals(ProductStatus.ACTIVE)) {
            throw new BadRequestException("Yalnız ACTIVE statuslu məhsul mağazaya təhkim edilə bilər");
        }

        if (storeProductRepository.existsByStoreIdAndProductId(storeEntity.getId(), product.getId())) {
            throw new ResourceAlreadyExistsException("Bu məhsul artıq həmin mağazanın çeşidinə əlavə edilib");
        }

        BigDecimal effectivePrice = request.sellingPrice() != null
                ? request.sellingPrice()
                : product.getBaseSellingPrice();

        if (effectivePrice.compareTo(product.getCostPrice()) < 0) {
            throw new BadRequestException("Mağaza satış qiyməti məhsulun maya dəyərindən aşağı ola bilməz");
        }

        StoreProductEntity storeProduct = storeProductMapper.mapCreateRequestToEntity(request);
        storeProduct.setStore(storeEntity);
        storeProduct.setProduct(product);
        storeProduct.setSellingPrice(effectivePrice);
        storeProduct.setStatus(StoreProductStatus.ACTIVE);
        storeProduct.setCreatedAt(Instant.now());
        storeProduct.setCreatedBy(getAuthCredentials());

        StoreProductEntity savedStoreProduct = storeProductRepository.saveAndFlush(storeProduct);

        return storeProductMapper.mapEntityToResponse(savedStoreProduct);
    }

    @Override
    @Transactional
    public StoreProductResponseDto updateStoreProductPrice(String storeProductId, UpdateStoreProductRequestDto request) {
        StoreProductEntity storeProductEntity = storeProductRepository.findWithDetailsById(storeProductId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza çeşid qeydi tapılmadı"));

        if (storeProductEntity.getStatus().equals(StoreProductStatus.DELISTED)
                || storeProductEntity.getProduct().getStatus().equals(ProductStatus.DISCONTINUED)) {
            throw new ConflictException("Satışdan çıxarılmış məhsulun mağaza qiyməti yenilənə bilməz");
        }

        if (request.sellingPrice().compareTo(storeProductEntity.getProduct().getCostPrice()) < 0) {
            throw new BadRequestException("Mağaza satış qiyməti məhsulun maya dəyərindən aşağı ola bilməz");
        }

        storeProductMapper.mapUpdateRequestToEntity(request, storeProductEntity);
        storeProductEntity.setUpdatedAt(Instant.now());
        storeProductEntity.setUpdatedBy(getAuthCredentials());

        StoreProductEntity savedStoreProduct = storeProductRepository.saveAndFlush(storeProductEntity);

        return storeProductMapper.mapEntityToResponse(savedStoreProduct);
    }

    @Override
    @Transactional
    public StoreProductResponseDto updateStatus(String storeProductId, StoreProductStatus newStatus) {
        StoreProductEntity storeProductEntity = storeProductRepository.findWithDetailsById(storeProductId)
                .orElseThrow(() -> new ResourceNotFoundException("Mağaza çeşid qeydi tapılmadı"));

        if (storeProductEntity.getStatus().equals(newStatus)) {
            return storeProductMapper.mapEntityToResponse(storeProductEntity);
        }

        if (newStatus != StoreProductStatus.DELISTED) {
            if (!storeProductEntity.getStore().getStatus().equals(StoreStatus.ACTIVE)) {
                throw new ConflictException("Mağaza ACTIVE olmadan məhsul satışa açıla bilməz");
            }

            if (!storeProductEntity.getProduct().getStatus().equals(ProductStatus.ACTIVE)) {
                throw new ConflictException("Mərkəzi kataloqda ACTIVE olmayan məhsul mağazada aktivləşdirilə bilməz");
            }

            if (storeProductEntity.getSellingPrice().compareTo(storeProductEntity.getProduct().getCostPrice()) < 0) {
                throw new BadRequestException("Mağaza satış qiyməti məhsulun maya dəyərindən aşağı ola bilməz");
            }
        }

        storeProductEntity.setStatus(newStatus);
        storeProductEntity.setUpdatedAt(Instant.now());
        storeProductEntity.setUpdatedBy(getAuthCredentials());

        StoreProductEntity savedStoreProduct = storeProductRepository.saveAndFlush(storeProductEntity);

        return storeProductMapper.mapEntityToResponse(savedStoreProduct);
    }

    @Override
    @Transactional
    public void syncBasePriceToStores(String productId) {
        ProductEntity productEntity = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));

        if (productEntity.getStatus().equals(ProductStatus.DISCONTINUED)) {
            throw new ConflictException("DISCONTINUED statuslu məhsulun qiyməti mağazalara sinxronizasiya edilə bilməz");
        }
        if (productEntity.getBaseSellingPrice().compareTo(productEntity.getCostPrice()) < 0) {
            throw new BadRequestException("Baza satış qiyməti maya dəyərindən aşağı ola bilməz");
        }

        storeProductRepository.syncBasePriceByProductId(
                productId,
                productEntity.getBaseSellingPrice(),
                StoreProductStatus.DELISTED,
                getAuthCredentials()
        );
    }

    private String getAuthCredentials() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return !Objects.isNull(auth) ? auth.getName() : "SYSTEM";
    }
}
