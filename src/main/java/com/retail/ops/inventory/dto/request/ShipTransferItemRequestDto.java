package com.retail.ops.inventory.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ShipTransferItemRequestDto(@NotBlank(message = "Transfer sətir ID-si boş ola bilməz")
                                         @Size(max = 36)
                                         String itemId,
                                         @NotNull(message = "Göndərilən miqdar boş ola bilməz")
                                         @DecimalMin(value = "0.000", message = "Göndərilən miqdar mənfi ola bilməz")
                                         @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                         BigDecimal shippedQuantity) {

}
