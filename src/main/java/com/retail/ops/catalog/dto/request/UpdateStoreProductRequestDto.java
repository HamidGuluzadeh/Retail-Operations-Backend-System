package com.retail.ops.catalog.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateStoreProductRequestDto(@NotNull(message = "Satış qiyməti boş ola bilməz")
                                           @DecimalMin(value = "0.01", message = "Satış qiyməti 0.01-dən kiçik ola bilməz")
                                           @DecimalMax(value = "999.99", message = "Satış qiyməti 999.99-dan böyük ola bilməz")
                                           @Digits(integer = 3, fraction = 2, message = "Satış qiyməti maksimum 3 tam və 2 onluq rəqəmdən ibarət olmalıdır")
                                           BigDecimal sellingPrice) {

}
