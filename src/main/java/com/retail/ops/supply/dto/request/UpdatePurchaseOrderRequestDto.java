package com.retail.ops.supply.dto.request;

import java.time.LocalDate;

public record UpdatePurchaseOrderRequestDto(LocalDate expectedDeliveryDate,
                                            String notes) {

}
