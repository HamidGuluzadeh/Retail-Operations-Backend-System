package com.retail.ops.supply.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseOrderRequestDto(@NotBlank(message = "Tədarükçü ID boş ola bilməz")
                                            String supplierId,
                                            @NotBlank(message = "Mağaza ID boş ola bilməz")
                                            String storeId,
                                            LocalDate expectedDeliveryDate,
                                            String notes,
                                            @NotEmpty(message = "Alış sifarişində ən azı 1 məhsul sətri olmalıdır")
                                            List<@Valid PurchaseOrderItemRequestDto> items) {

}
