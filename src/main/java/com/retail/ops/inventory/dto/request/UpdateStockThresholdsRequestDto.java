package com.retail.ops.inventory.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateStockThresholdsRequestDto(@NotNull(message = "Minimum stok həddi boş ola bilməz")
                                              @DecimalMin(value = "0.000", message = "Minimum stok həddi mənfi ola bilməz")
                                              @Digits(integer = 3, fraction = 3, message = "Minimum stok həddi formatı düzgün deyil")
                                              BigDecimal minStockLevel,
                                              @DecimalMin(value = "0.000", message = "Maksimum stok həddi mənfi ola bilməz")
                                              @Digits(integer = 3, fraction = 3, message = "Maksimum stok həddi formatı düzgün deyil")
                                              BigDecimal maxStockLevel) {

}
