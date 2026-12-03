package com.retail.ops.catalog.service.implement;

import com.retail.ops.catalog.dto.request.AddBarcodeRequestDto;
import com.retail.ops.catalog.dto.request.CreateProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductPriceRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductRequestDto;
import com.retail.ops.catalog.dto.response.ProductResponseDto;
import com.retail.ops.catalog.entity.CategoryEntity;
import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import com.retail.ops.catalog.entity.ProductEntity;
import com.retail.ops.catalog.mapper.ProductMapper;
import com.retail.ops.catalog.model.CategoryStatus;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.StoreProductStatus;
import com.retail.ops.catalog.repository.CategoryRepository;
import com.retail.ops.catalog.repository.ProductBarcodeRepository;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.repository.StoreProductRepository;
import com.retail.ops.catalog.service.ProductService;
import com.retail.ops.common.exception.BadRequestException;
import com.retail.ops.common.exception.ConflictException;
import com.retail.ops.common.exception.ResourceAlreadyExistsException;
import com.retail.ops.common.exception.ResourceNotFoundException;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ProductServiceImpl implements ProductService {
    ProductRepository productRepository;
    CategoryRepository categoryRepository;
    ProductBarcodeRepository productBarcodeRepository;
    StoreProductRepository storeProductRepository;
    ProductMapper productMapper;

    @Override
    public Page<ProductResponseDto> getProducts(String keyword, String categoryId, String brand, ProductStatus status, Pageable pageable) {
        String pattern = (!Objects.isNull(keyword) && !keyword.isBlank()) ? "%" + keyword.trim().toLowerCase() + "%" : null;
        String categoryFilter = (!Objects.isNull(categoryId) && !categoryId.isBlank()) ? categoryId : null;
        String brandFilter = (!Objects.isNull(brand) && !brand.isBlank()) ? brand.trim().toLowerCase() : null;

        Page<ProductEntity> page = productRepository.searchProducts(pattern, categoryFilter, brandFilter, status, pageable);
        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        List<String> productIds = new ArrayList<>();
        for (ProductEntity product : page.getContent()) {
            productIds.add(product.getId());
        }

        Map<String, List<ProductBarcodeEntity>> barcodeMap = new HashMap<>();
        for (ProductBarcodeEntity barcode : productBarcodeRepository.findAllByProductIdInOrderByIsPrimaryDescCreatedAtAsc(productIds)) {
            barcodeMap.computeIfAbsent(barcode.getProduct().getId(), k -> new ArrayList<>()).add(barcode);
        }

        return page.map(product -> productMapper.mapEntityToResponse(
                product,
                barcodeMap.getOrDefault(product.getId(), List.of())
        ));
    }

    @Override
    public ProductResponseDto getProductById(String productId) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));

        List<ProductBarcodeEntity> barcodes =
                productBarcodeRepository.findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(product.getId());

        return productMapper.mapEntityToResponse(product, barcodes);
    }

    @Override
    public ProductResponseDto getProductBySku(String sku) {
        ProductEntity product = productRepository.findBySku(sku.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("SKU üzrə məhsul tapılmadı"));

        List<ProductBarcodeEntity> barcodes =
                productBarcodeRepository.findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(product.getId());

        return productMapper.mapEntityToResponse(product, barcodes);
    }

    @Override
    public ProductResponseDto getProductByBarcode(String barcode) {
        ProductBarcodeEntity barcodeEntity = productBarcodeRepository.findByBarcode(barcode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Barkod üzrə məhsul tapılmadı"));

        ProductEntity product = barcodeEntity.getProduct();
        List<ProductBarcodeEntity> barcodes =
                productBarcodeRepository.findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(product.getId());

        return productMapper.mapEntityToResponse(product, barcodes);
    }

    @Override
    @Transactional
    public ProductResponseDto createProduct(CreateProductRequestDto request) {
        if (productRepository.existsBySku(request.sku().trim().toUpperCase())) {
            throw new ResourceAlreadyExistsException("Bu SKU kodu artıq mövcuddur");
        }

        CategoryEntity category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı"));

        if (!category.getStatus().equals(CategoryStatus.ACTIVE)) {
            throw new BadRequestException("Yalnız ACTIVE statuslu kateqoriya seçilə bilər");
        }

        if (request.baseSellingPrice().compareTo(request.costPrice()) < 0) {
            throw new BadRequestException("Satış qiyməti maya dəyərindən aşağı ola bilməz");
        }

        if ((request.storageCondition().equals(StorageCondition.CHILLED)
                || request.storageCondition().equals(StorageCondition.FROZEN)) && Objects.isNull(request.shelfLifeDays())) {
            throw new BadRequestException("Soyudulmuş və dondurulmuş məhsullar üçün yararlılıq müddəti mütləqdir");
        }

        ProductEntity product = productMapper.mapCreateRequestToEntity(request);
        product.setSku(request.sku().trim().toUpperCase());
        product.setName(request.name().trim());
        product.setDescription(request.description() != null ? request.description().trim() : null);
        product.setCategory(category);
        product.setBrand(request.brand() != null ? request.brand().trim() : null);
        product.setStatus(ProductStatus.DRAFT);
        product.setCreatedAt(Instant.now());
        product.setCreatedBy(getAuthCredentials());

        ProductEntity savedProduct = productRepository.saveAndFlush(product);
        List<ProductBarcodeEntity> savedBarcodes = saveInitialBarcodes(savedProduct, request.barcodes());

        return productMapper.mapEntityToResponse(savedProduct, savedBarcodes);
    }

    @Override
    @Transactional
    public ProductResponseDto updateProduct(String productId, UpdateProductRequestDto request) {
        ProductEntity product = findModifiableProduct(productId);

        CategoryEntity category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı"));

        if (!category.getStatus().equals(CategoryStatus.ACTIVE)) {
            throw new BadRequestException("Yalnız ACTIVE statuslu kateqoriya seçilə bilər");
        }

        if ((request.storageCondition().equals(StorageCondition.CHILLED)
                || request.storageCondition().equals(StorageCondition.FROZEN)) && Objects.isNull(request.shelfLifeDays())) {
            throw new BadRequestException("Soyudulmuş və dondurulmuş məhsullar üçün yararlılıq müddəti mütləqdir");
        }

        productMapper.mapUpdateRequestToEntity(request, product);
        product.setName(request.name().trim());
        product.setDescription(request.description() != null ? request.description().trim() : null);
        product.setCategory(category);
        product.setBrand(request.brand() != null ? request.brand().trim() : null);
        product.setUpdatedAt(Instant.now());
        product.setUpdatedBy(getAuthCredentials());

        return mapWithBarcodes(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponseDto updateProductPrice(String productId, UpdateProductPriceRequestDto request) {
        ProductEntity product = findModifiableProduct(productId);

        if (request.baseSellingPrice().compareTo(request.costPrice()) < 0) {
            throw new BadRequestException("Satış qiyməti maya dəyərindən aşağı ola bilməz");
        }

        productMapper.mapUpdatePriceRequestToEntity(request, product);
        product.setUpdatedAt(Instant.now());
        product.setUpdatedBy(getAuthCredentials());

        return mapWithBarcodes(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponseDto updateStatus(String productId, ProductStatus newStatus) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));

        if (product.getStatus().equals(newStatus)) {
            return mapWithBarcodes(product);
        }

        if (product.getStatus().equals(ProductStatus.DISCONTINUED)) {
            throw new ConflictException("DISCONTINUED statuslu məhsulun statusu dəyişdirilə bilməz");
        }

        if (newStatus.equals(ProductStatus.DRAFT)) {
            throw new ConflictException("Məhsul yenidən DRAFT statusuna qaytarıla bilməz");
        }

        if (newStatus.equals(ProductStatus.ACTIVE)) {
            if (!product.getCategory().getStatus().equals(CategoryStatus.ACTIVE)) {
                throw new ConflictException("Kateqoriya ACTIVE olmadan məhsul aktivləşdirilə bilməz");
            }

            if (productBarcodeRepository.countByProductId(productId) == 0) {
                throw new BadRequestException("Məhsulu aktivləşdirmək üçün ən azı 1 barkod əlavə edilməlidir");
            }

            if (product.getBaseSellingPrice().compareTo(product.getCostPrice()) < 0) {
                throw new BadRequestException("Satış qiyməti maya dəyərindən aşağı ola bilməz");
            }
        } else if (newStatus.equals(ProductStatus.DISCONTINUED)) {
            storeProductRepository.delistAllByProductId(productId, StoreProductStatus.DELISTED, getAuthCredentials());
        }

        product.setStatus(newStatus);
        product.setUpdatedAt(Instant.now());
        product.setUpdatedBy(getAuthCredentials());

        return mapWithBarcodes(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponseDto addBarcode(String productId, AddBarcodeRequestDto request) {
        ProductEntity product = findModifiableProduct(productId);

        if (productBarcodeRepository.existsByBarcode(request.barcode().trim())) {
            throw new ResourceAlreadyExistsException("Bu barkod artıq sistemdə mövcuddur");
        }

        long existingCount = productBarcodeRepository.countByProductId(productId);
        boolean shouldBePrimary = existingCount == 0 || Boolean.TRUE.equals(request.isPrimary());

        if (shouldBePrimary && existingCount > 0) {
            productBarcodeRepository.clearPrimaryBarcode(productId);
        }

        ProductBarcodeEntity barcodeEntity = productMapper.mapCreateBarcodeRequestToEntity(request);
        barcodeEntity.setProduct(product);
        barcodeEntity.setBarcode(request.barcode().trim());
        barcodeEntity.setIsPrimary(shouldBePrimary);
        barcodeEntity.setCreatedAt(Instant.now());
        barcodeEntity.setCreatedBy(getAuthCredentials());

        productBarcodeRepository.saveAndFlush(barcodeEntity);

        return mapWithBarcodes(product);
    }

    @Override
    @Transactional
    public ProductResponseDto setPrimaryBarcode(String productId, String barcodeId) {
        ProductEntity product = findModifiableProduct(productId);

        ProductBarcodeEntity targetBarcode = productBarcodeRepository.findByIdAndProductId(barcodeId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Barkod bu məhsulda tapılmadı"));

        if (!Boolean.TRUE.equals(targetBarcode.getIsPrimary())) {
            productBarcodeRepository.clearPrimaryBarcode(productId);
            targetBarcode.setIsPrimary(true);
            productBarcodeRepository.saveAndFlush(targetBarcode);
        }

        return mapWithBarcodes(product);
    }

    @Override
    @Transactional
    public void removeBarcode(String productId, String barcodeId) {
        ProductEntity product = findModifiableProduct(productId);

        ProductBarcodeEntity targetBarcode = productBarcodeRepository.findByIdAndProductId(barcodeId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Barkod bu məhsulda tapılmadı"));

        if (product.getStatus().equals(ProductStatus.ACTIVE) && productBarcodeRepository.countByProductId(productId) <= 1) {
            throw new BadRequestException("ACTIVE statuslu məhsulun sonuncu barkodu silinə bilməz");
        }

        boolean isPrimary = Boolean.TRUE.equals(targetBarcode.getIsPrimary());
        productBarcodeRepository.delete(targetBarcode);
        productBarcodeRepository.flush();

        if (isPrimary) {
            List<ProductBarcodeEntity> remaining = productBarcodeRepository.findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(productId);
            if (!remaining.isEmpty()) {
                remaining.getFirst().setIsPrimary(true);
                productBarcodeRepository.saveAndFlush(remaining.getFirst());
            }
        }
    }

    private ProductEntity findModifiableProduct(String productId) {
        ProductEntity product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Məhsul tapılmadı"));

        if (product.getStatus().equals(ProductStatus.DISCONTINUED)) {
            throw new ConflictException("DISCONTINUED statuslu məhsul üzərində əməliyyat aparıla bilməz");
        }

        return product;
    }

    private List<ProductBarcodeEntity> saveInitialBarcodes(ProductEntity product, List<AddBarcodeRequestDto> barcodeRequests) {
        if (Objects.isNull(barcodeRequests) || barcodeRequests.isEmpty()) {
            return List.of();
        }

        Set<String> seenBarcodes = new HashSet<>();
        boolean hasExplicitPrimary = false;

        for (AddBarcodeRequestDto item : barcodeRequests) {
            if (!seenBarcodes.add(item.barcode().trim())) {
                throw new BadRequestException("Sorğuda təkrarlanan barkod var");
            }

            if (productBarcodeRepository.existsByBarcode(item.barcode().trim())) {
                throw new ResourceAlreadyExistsException("Bu barkod artıq sistemdə mövcuddur");
            }

            if (Boolean.TRUE.equals(item.isPrimary())) {
                if (hasExplicitPrimary) {
                    throw new BadRequestException("Bir məhsulun yalnız bir əsas barkodu ola bilər");
                }
                hasExplicitPrimary = true;
            }
        }

        List<ProductBarcodeEntity> entities = new ArrayList<>();
        for (int i = 0; i < barcodeRequests.size(); i++) {
            AddBarcodeRequestDto item = barcodeRequests.get(i);
            ProductBarcodeEntity entity = productMapper.mapCreateBarcodeRequestToEntity(item);
            entity.setProduct(product);
            entity.setBarcode(item.barcode().trim());
            entity.setIsPrimary((!hasExplicitPrimary && i == 0) || Boolean.TRUE.equals(item.isPrimary()));
            entities.add(entity);
        }

        return productBarcodeRepository.saveAllAndFlush(entities);
    }

    private ProductResponseDto mapWithBarcodes(ProductEntity product) {
        List<ProductBarcodeEntity> barcodes =
                productBarcodeRepository.findAllByProductIdOrderByIsPrimaryDescCreatedAtAsc(product.getId());

        return productMapper.mapEntityToResponse(product, barcodes);
    }

    private String getAuthCredentials() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return !Objects.isNull(auth) ? auth.getName() : "SYSTEM";
    }
}
