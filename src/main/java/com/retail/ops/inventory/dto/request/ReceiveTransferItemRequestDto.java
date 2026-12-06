package com.retail.ops.inventory.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiveTransferItemRequestDto(@NotBlank(message = "Transfer sətir ID-si boş ola bilməz")
                                            @Size(max = 36)
                                            String itemId,
                                            @NotNull(message = "Qəbul edilən miqdar boş ola bilməz")
                                            @DecimalMin(value = "0.000", message = "Qəbul edilən miqdar mənfi ola bilməz")
                                            @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                            BigDecimal receivedQuantity,
                                            @Size(max = 60, message = "Partiya nömrəsi maksimum 60 simvol ola bilər")
                                            String batchNumber,
                                            LocalDate manufactureDate,
                                            LocalDate expiryDate) {

}
