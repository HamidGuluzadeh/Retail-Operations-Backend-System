package com.retail.ops.pos.mapper;

import com.retail.ops.pos.dto.request.OpenShiftRequestDto;
import com.retail.ops.pos.dto.response.CashierShiftResponseDto;
import com.retail.ops.pos.entity.CashierShiftEntity;
import com.retail.ops.staff.entity.EmployeeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CashierShiftMapper {

    @Mapping(target = "storeId", source = "store.id")
    @Mapping(target = "storeName", source = "store.name")
    @Mapping(target = "registerId", source = "register.id")
    @Mapping(target = "registerCode", source = "register.registerCode")
    @Mapping(target = "cashierId", source = "cashier.id")
    @Mapping(target = "cashierName", source = "cashier", qualifiedByName = "formatEmployeeName")
    @Mapping(target = "closedBy", source = "closedBy.id")
    @Mapping(target = "closedByName", source = "closedBy", qualifiedByName = "formatEmployeeName")
    CashierShiftResponseDto mapEntityToResponse(CashierShiftEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "store", ignore = true)
    @Mapping(target = "register", ignore = true)
    @Mapping(target = "cashier", ignore = true)
    @Mapping(target = "closedBy", ignore = true)
    @Mapping(target = "shiftNumber", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "openedAt", ignore = true)
    @Mapping(target = "closedAt", ignore = true)
    @Mapping(target = "expectedCash", ignore = true)
    @Mapping(target = "countedCash", ignore = true)
    @Mapping(target = "cashVariance", ignore = true)
    @Mapping(target = "totalCashSales", ignore = true)
    @Mapping(target = "totalCardSales", ignore = true)
    @Mapping(target = "totalOtherSales", ignore = true)
    @Mapping(target = "totalRefunds", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    CashierShiftEntity mapCreateRequestToEntity(OpenShiftRequestDto request);

    @Named("formatEmployeeName")
    default String formatEmployeeName(EmployeeEntity employee) {
        if (employee == null) {
            return null;
        }
        return employee.getFirstName() + " " + employee.getLastName();
    }

}