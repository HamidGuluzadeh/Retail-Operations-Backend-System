package com.retail.ops.pos.mapper;

import com.retail.ops.pos.dto.request.CreateCashRegisterRequestDto;
import com.retail.ops.pos.dto.request.UpdateCashRegisterRequestDto;
import com.retail.ops.pos.dto.response.CashRegisterResponseDto;
import com.retail.ops.pos.entity.CashRegisterEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CashRegisterMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeName", source = "store.name")
    CashRegisterResponseDto mapEntityToResponse(CashRegisterEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    CashRegisterEntity mapCreateRequestToEntity(CreateCashRegisterRequestDto request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void mapUpdateRequestToEntity(UpdateCashRegisterRequestDto request, @MappingTarget CashRegisterEntity entity);

}