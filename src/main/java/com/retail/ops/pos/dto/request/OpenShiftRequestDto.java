package com.retail.ops.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OpenShiftRequestDto(@NotBlank(message = "Mağaza ID-si mütləqdir")
                                  @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                  String storeId,
                                  @NotBlank(message = "Kassa ID-si mütləqdir")
                                  @Size(max = 36, message = "Kassa ID-si maksimum 36 simvol ola bilər")
                                  String registerId,
                                  @NotBlank(message = "Kassir ID-si mütləqdir")
                                  @Size(max = 36, message = "Kassir ID-si maksimum 36 simvol ola bilər")
                                  String cashierId,
                                  @NotNull(message = "Açılış nağd pul qalığı mütləqdir")
                                  @DecimalMin(value = "0.00", message = "Açılış nağd pul qalığı mənfi ola bilməz")
                                  @Digits(integer = 8, fraction = 2, message = "Açılış nağd pul qalığı düzgün formatda deyil")
                                  BigDecimal openingFloat,
                                  @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                  String notes) {

}
