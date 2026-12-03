package com.retail.ops.catalog.service;

import com.retail.ops.catalog.dto.request.AssignStoreProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateStoreProductRequestDto;
import com.retail.ops.catalog.dto.response.StoreProductResponseDto;
import com.retail.ops.catalog.model.StoreProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface StoreProductService {

    Page<StoreProductResponseDto> getStoreProducts(String storeId, String keyword, String categoryId, StoreProductStatus status, Pageable pageable);

    StoreProductResponseDto getStoreProductById(String storeProductId);

    StoreProductResponseDto getStoreProductByStoreAndProduct(String storeId, String productId);

    StoreProductResponseDto getStoreProductByBarcode(String storeId, String barcode);

    StoreProductResponseDto assignProductToStore(AssignStoreProductRequestDto request);

    StoreProductResponseDto updateStoreProductPrice(String storeProductId, UpdateStoreProductRequestDto request);

    StoreProductResponseDto updateStatus(String storeProductId, StoreProductStatus newStatus);

    void syncBasePriceToStores(String productId);

}
