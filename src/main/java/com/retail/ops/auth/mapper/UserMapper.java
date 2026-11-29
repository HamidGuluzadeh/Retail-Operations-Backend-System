package com.retail.ops.auth.mapper;

import com.retail.ops.auth.dto.response.UserResponseDto;
import com.retail.ops.auth.entity.UserEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UserMapper {

    @Mapping(target = "employeeId", source = "employee.id")
    @Mapping(target = "storeId", source = "employee.store.id")
    @Mapping(target = "firstName", source = "employee.firstName")
    @Mapping(target = "lastName", source = "employee.lastName")
    @Mapping(target = "role", source = "employee.role")
    @Mapping(target = "status", source = "employee.status")
    UserResponseDto mapEntityToResponse(UserEntity entity);

}
