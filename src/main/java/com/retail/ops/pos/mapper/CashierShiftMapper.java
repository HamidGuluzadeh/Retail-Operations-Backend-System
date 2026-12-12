package com.retail.ops.pos.mapper;

import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.staff.entity.EmployeeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CashierShiftMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeName", source = "store.name")
    @Mapping(target = "registerId", source = "register.id")
    @Mapping(target = "registerCode", source = "register.registerCode")
    @Mapping(target = "cashierId", source = "cashier.id")
    @Mapping(target = "cashierName", source = "cashier", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "closedById", source = "closedBy.id")
    @Mapping(target = "closedByName", source = "closedBy", qualifiedByName = "formatEmployeeName")
    CashierShiftResponseDto toResponseDto(CashierShiftEntity entity);

    @Named("formatEmployeeName")
    default String formatEmployeeName(EmployeeEntity employee) {
        if (employee == null) {
            return null;
        }
        return employee.getFirstName() + " " + employee.getLastName();
    }
}