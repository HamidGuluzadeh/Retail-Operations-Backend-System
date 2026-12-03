package com.retail.ops.catalog.service.implement;

import com.retail.ops.auth.repository.UserRepository;
import com.retail.ops.catalog.dto.request.CreateCategoryRequestDto;
import com.retail.ops.catalog.dto.request.UpdateCategoryRequestDto;
import com.retail.ops.catalog.dto.response.CategoryResponseDto;
import com.retail.ops.catalog.entity.CategoryEntity;
import com.retail.ops.catalog.mapper.CategoryMapper;
import com.retail.ops.catalog.model.CategoryStatus;
import com.retail.ops.catalog.model.ProductStatus;
import com.retail.ops.catalog.repository.CategoryRepository;
import com.retail.ops.catalog.repository.ProductRepository;
import com.retail.ops.catalog.service.CategoryService;
import com.retail.ops.common.exception.*;
import jakarta.transaction.Transactional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CategoryServiceImpl implements CategoryService {
    CategoryRepository categoryRepository;
    ProductRepository productRepository;
    CategoryMapper categoryMapper;

    @Override
    public Page<CategoryResponseDto> getCategories(String keyword, String parentId, CategoryStatus status, Pageable pageable) {
        String pattern = (!Objects.isNull(keyword) && !keyword.isBlank()) ? "%" + keyword.trim().toLowerCase() + "%" : null;
        String parentFilter = (!Objects.isNull(parentId) && !parentId.isBlank()) ? parentId : null;

        return categoryRepository.searchCategories(pattern, parentFilter, status, pageable)
                .map(categoryMapper::mapEntityToResponse);
    }

    @Override
    public List<CategoryResponseDto> getSubCategories(String parentId) {
        if (!categoryRepository.existsById(parentId)) {
            throw new ResourceNotFoundException("Üst kateqoriya tapılmadı");
        }

        return categoryRepository.findAllByParentId(parentId).stream()
                .map(categoryMapper::mapEntityToResponse)
                .toList();
    }

    @Override
    public CategoryResponseDto getCategoryById(String categoryId) {
        CategoryEntity category = categoryRepository.findWithParentById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı"));

        return categoryMapper.mapEntityToResponse(category);
    }

    @Override
    public CategoryResponseDto getCategoryByCode(String code) {
        CategoryEntity category = categoryRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı: "));

        return categoryMapper.mapEntityToResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponseDto createCategory(CreateCategoryRequestDto request) {
        if (categoryRepository.existsByCode(request.code().trim().toUpperCase())) {
            throw new ResourceAlreadyExistsException("Bu kateqoriya kodu artıq mövcuddur");
        }

        CategoryEntity category = categoryMapper.mapCreateRequestToEntity(request);
        category.setCode(request.code().trim().toUpperCase());
        category.setName(request.name().trim());
        category.setParent(resolveParent(request.parentId(), null));
        category.setStatus(CategoryStatus.ACTIVE);
        category.setCreatedAt(Instant.now());
        category.setCreatedBy(getAuthCredentials());

        CategoryEntity savedCategory = categoryRepository.save(category);

        return categoryMapper.mapEntityToResponse(savedCategory);
    }

    @Override
    @Transactional
    public CategoryResponseDto updateCategory(String categoryId, UpdateCategoryRequestDto request) {
        CategoryEntity category = categoryRepository.findWithParentById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı"));

        if (category.getStatus().equals(CategoryStatus.ARCHIVED)) {
            throw new ConflictException("Arxivlənmiş kateqoriya redaktə edilə bilməz");
        }

        categoryMapper.mapUpdateRequestToEntity(request, category);
        category.setName(request.name().trim());
        category.setParent(resolveParent(request.parentId(), categoryId));
        category.setUpdatedAt(Instant.now());
        category.setUpdatedBy(getAuthCredentials());

        CategoryEntity savedCategory = categoryRepository.saveAndFlush(category);

        return categoryMapper.mapEntityToResponse(savedCategory);
    }

    @Override
    @Transactional
    public CategoryResponseDto updateStatus(String categoryId, CategoryStatus newStatus) {
        CategoryEntity category = categoryRepository.findWithParentById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kateqoriya tapılmadı: " + categoryId));

        if (category.getStatus().equals(newStatus)) {
            return categoryMapper.mapEntityToResponse(category);
        }

        if (category.getStatus().equals(CategoryStatus.ARCHIVED)) {
            throw new ConflictException("Arxivlənmiş kateqoriyanın statusu dəyişdirilə bilməz");
        }

        if (newStatus.equals(CategoryStatus.ACTIVE)) {
            if (category.getParent() != null && category.getParent().getStatus() != CategoryStatus.ACTIVE) {
                throw new ConflictException("Üst kateqoriya ACTIVE olmadan alt kateqoriya aktivləşdirilə bilməz");
            }
        } else {
            if (categoryRepository.existsByParentIdAndStatus(categoryId, CategoryStatus.ACTIVE)) {
                throw new ConflictException("Tərkibində aktiv alt kateqoriya olan kateqoriya deaktiv/arxiv edilə bilməz");
            }

            if (productRepository.existsByCategoryIdAndStatusNot(categoryId, ProductStatus.DISCONTINUED)) {
                throw new ConflictException("Tərkibində aktiv və ya qaralama məhsullar olan kateqoriya deaktiv/arxiv edilə bilməz");
            }
        }

        category.setStatus(newStatus);
        category.setUpdatedAt(Instant.now());
        category.setUpdatedBy(getAuthCredentials());

        CategoryEntity savedCategory = categoryRepository.saveAndFlush(category);

        return categoryMapper.mapEntityToResponse(savedCategory);
    }

    private CategoryEntity resolveParent(String parentId, String currentCategoryId) {
        if (Objects.isNull(parentId) || parentId.isBlank()) {
            return null;
        }

        if (parentId.equals(currentCategoryId)) {
            throw new BadRequestException("Kateqoriya özünün üst kateqoriyası ola bilməz");
        }

        CategoryEntity parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Üst kateqoriya tapılmadı"));

        if (parent.getStatus() != CategoryStatus.ACTIVE) {
            throw new BadRequestException("Yalnız ACTIVE statuslu kateqoriya üst kateqoriya kimi seçilə bilər");
        }

        for (CategoryEntity cursor = parent.getParent(); !Objects.isNull(cursor); cursor = cursor.getParent()) {
            if (cursor.getId().equals(currentCategoryId)) {
                throw new BadRequestException("Dövri kateqoriya hierarxiyası yaradıla bilməz");
            }
        }

        return parent;
    }

    private String getAuthCredentials() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return !Objects.isNull(auth) ? auth.getName() : "SYSTEM";
    }
}
