package com.retail.ops.catalog.mapper;

import com.retail.ops.catalog.dto.request.AddBarcodeRequestDto;
import com.retail.ops.catalog.dto.request.CreateProductRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductPriceRequestDto;
import com.retail.ops.catalog.dto.request.UpdateProductRequestDto;
import com.retail.ops.catalog.dto.response.ProductBarcodeResponseDto;
import com.retail.ops.catalog.dto.response.ProductResponseDto;
import com.retail.ops.catalog.entity.ProductBarcodeEntity;
import com.retail.ops.catalog.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ProductMapper {

    ProductBarcodeResponseDto mapBarcodeEntityToResponse(ProductBarcodeEntity entity);

    List<ProductBarcodeResponseDto> mapBarcodeEntitiesToResponses(List<ProductBarcodeEntity> entities);

    @Mapping(target = "categoryId", source = "product.category.id")
    @Mapping(target = "categoryCode", source = "product.category.code")
    @Mapping(target = "categoryName", source = "product.category.name")
    @Mapping(target = "barcodes", source = "barcodes")
    ProductResponseDto mapEntityToResponse(ProductEntity product, List<ProductBarcodeEntity> barcodes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    ProductEntity mapCreateRequestToEntity(CreateProductRequestDto request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "sku", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "costPrice", ignore = true)
    @Mapping(target = "baseSellingPrice", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void mapUpdateRequestToEntity(UpdateProductRequestDto request, @MappingTarget ProductEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "sku", ignore = true)
    @Mapping(target = "name", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "brand", ignore = true)
    @Mapping(target = "unitOfMeasure", ignore = true)
    @Mapping(target = "storageCondition", ignore = true)
    @Mapping(target = "shelfLifeDays", ignore = true)
    @Mapping(target = "vatRate", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void mapUpdatePriceRequestToEntity(UpdateProductPriceRequestDto request, @MappingTarget ProductEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    ProductBarcodeEntity mapCreateBarcodeRequestToEntity(AddBarcodeRequestDto request);

}
