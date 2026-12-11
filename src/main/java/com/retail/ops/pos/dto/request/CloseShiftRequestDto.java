package com.retail.ops.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CloseShiftRequestDto(@NotNull(message = "Sayılan nağd pul məbləği mütləqdir")
                                   @DecimalMin(value = "0.00", message = "Sayılan nağd pul məbləği mənfi ola bilməz")
                                   @Digits(integer = 8, fraction = 2, message = "Sayılan nağd pul məbləği düzgün formatda deyil")
                                   BigDecimal countedCash,
                                   @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                   String notes) {

}
