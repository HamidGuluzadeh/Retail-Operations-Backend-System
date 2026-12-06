package com.retail.ops.inventory.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record StockTransferItemRequestDto(@NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                          @Size(max = 36)
                                          String productId,
                                          @Size(max = 36)
                                          String batchId,
                                          @NotNull(message = "Tələb olunan miqdar boş ola bilməz")
                                          @DecimalMin(value = "0.001", message = "Tələb olunan miqdar 0-dan böyük olmalıdır")
                                          @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                          BigDecimal requestedQuantity) {

}
