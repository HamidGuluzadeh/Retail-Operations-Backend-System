package com.retail.ops.catalog.service;

import com.retail.ops.catalog.dto.request.AddBarcodeRequestDto;
import com.retail.ops.catalog.dto.request.CreateProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductPriceRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductRequestDto;
import com.retail.ops.catalog.dto.response.ProductResponseDto;
import com.retail.ops.catalog.model.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductService {

    Page<ProductResponseDto> getProducts(String keyword, String categoryId, String brand, ProductStatus status, Pageable pageable);

    ProductResponseDto getProductById(String productId);

    ProductResponseDto getProductBySku(String sku);

    ProductResponseDto getProductByBarcode(String barcode);

    ProductResponseDto createProduct(CreateProductRequestDto request);

    ProductResponseDto updateProduct(String productId, UpdateProductRequestDto request);

    ProductResponseDto updateProductPrice(String productId, UpdateProductPriceRequestDto request);

    ProductResponseDto updateStatus(String productId, ProductStatus newStatus);

    ProductResponseDto addBarcode(String productId, AddBarcodeRequestDto request);

    ProductResponseDto setPrimaryBarcode(String productId, String barcodeId);

    void removeBarcode(String productId, String barcodeId);

}
