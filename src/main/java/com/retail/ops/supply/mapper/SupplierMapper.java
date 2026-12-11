package com.retail.ops.supply.mapper;

import com.retail.ops.supply.dto.request.CreateSupplierRequestDto;
import com.retail.ops.supply.dto.request.UpdateSupplierRequestDto;
import com.retail.ops.supply.dto.response.SupplierResponseDto;
import com.retail.ops.supply.entity.SupplierEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface SupplierMapper {

    SupplierResponseDto mapEntityToResponse(SupplierEntity supplierEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "taxId", ignore = true)
    @Mapping(target = "paymentTermsDays", ignore = true)
    @Mapping(target = "leadTimeDays", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    SupplierEntity mapCreateRequestToEntity(CreateSupplierRequestDto request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "taxId", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateEntityFromRequest(UpdateSupplierRequestDto request, @MappingTarget SupplierEntity entity);

}