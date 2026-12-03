package com.retail.ops.catalog.service;

import com.retail.ops.catalog.dto.request.CreateCategoryRequestDto;
import com.retail.ops.catalog.dto.request.UpdateCategoryRequestDto;
import com.retail.ops.catalog.dto.response.CategoryResponseDto;
import com.retail.ops.catalog.model.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CategoryService {

    Page<CategoryResponseDto> getCategories(String keyword, String parentId, CategoryStatus status, Pageable pageable);

    List<CategoryResponseDto> getSubCategories(String parentId);

    CategoryResponseDto getCategoryById(String categoryId);

    CategoryResponseDto getCategoryByCode(String code);

    CategoryResponseDto createCategory(CreateCategoryRequestDto request);

    CategoryResponseDto updateCategory(String categoryId, UpdateCategoryRequestDto request);

    CategoryResponseDto updateStatus(String categoryId, CategoryStatus newStatus);

}
