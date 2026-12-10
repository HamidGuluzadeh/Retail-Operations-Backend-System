package com.retail.ops.supply.dto.request;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PurchaseOrderItemRequestDto(@NotBlank(message = "Məhsul ID boş ola bilməz")
                                          String productId,
                                          @NotNull(message = "Sifariş miqdarı boş ola bilməz")
                                          @Positive(message = "Sifariş miqdarı 0-dan böyük olmalıdır")
                                          @Digits(integer = 7, fraction = 3, message = "Miqdar formatı yanlışdır (maksimum 7 tam, 3 kəsr rəqəm)")
                                          BigDecimal orderedQuantity,
                                          @NotNull(message = "Vahid alış qiyməti boş ola bilməz")
                                          @Positive(message = "Vahid alış qiyməti 0-dan böyük olmalıdır")
                                          @Digits(integer = 4, fraction = 2, message = "Qiymət formatı yanlışdır (maksimum 4 tam, 2 kəsr rəqəm)")
                                          BigDecimal unitPrice) {

}
