package com.retail.ops.catalog.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateProductPriceRequestDto(@NotNull(message = "Maya dəyəri boş ola bilməz")
                                           @DecimalMin(value = "0.0001", message = "Maya dəyəri 0.0001-dən kiçik ola bilməz")
                                           @DecimalMax(value = "999.9999", message = "Maya dəyəri 999.9999-dan böyük ola bilməz")
                                           @Digits(integer = 3, fraction = 4, message = "Maya dəyəri maksimum 3 tam və 4 onluq rəqəmdən ibarət olmalıdır")
                                           BigDecimal costPrice,
                                           @NotNull(message = "Baza satış qiyməti boş ola bilməz")
                                           @DecimalMin(value = "0.01", message = "Baza satış qiyməti 0.01-dən kiçik ola bilməz")
                                           @DecimalMax(value = "999.99", message = "Baza satış qiyməti 999.99-dan böyük ola bilməz")
                                           @Digits(integer = 3, fraction = 2, message = "Baza satış qiyməti maksimum 3 tam və 2 onluq rəqəmdən ibarət olmalıdır")
                                           BigDecimal baseSellingPrice) {

}
