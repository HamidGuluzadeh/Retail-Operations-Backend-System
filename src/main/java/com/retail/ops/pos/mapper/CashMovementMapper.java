package com.retail.ops.pos.mapper;

import com.retail.ops.pos.dto.request.CreateCashMovementRequestDto;
import com.retail.ops.pos.dto.response.CashMovementResponseDto;
import com.retail.ops.pos.entity.CashMovementEntity;
import com.retail.ops.staff.entity.EmployeeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CashMovementMapper {

    @Mapping(target = "shiftId", source = "shift.id")
    @Mapping(target = "shiftNumber", source = "shift.shiftNumber")
    @Mapping(target = "performedBy", source = "performedBy.id")
    @Mapping(target = "performedByName", source = "performedBy", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "approvedBy", source = "approvedBy.id")
    @Mapping(target = "approvedByName", source = "approvedBy", qualifiedByName = "formatEmployeeName")
    CashMovementResponseDto mapEntityToResponse(CashMovementEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "shift", ignore = true)
    @Mapping(target = "performedBy", ignore = true)
    @Mapping(target = "approvedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    CashMovementEntity mapCreateRequestToEntity(CreateCashMovementRequestDto request);

    @Named("formatEmployeeName")
    default String formatEmployeeName(EmployeeEntity employee) {
        if (employee == null) {
            return null;
        }
        return employee.getFirstName() + " " + employee.getLastName();
    }

}