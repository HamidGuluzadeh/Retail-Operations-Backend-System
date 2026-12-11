package com.retail.ops.pos.dto.request;

import com.retail.ops.pos.model.CashMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCashMovementRequestDto(@NotBlank(message = "Növbə ID-si mütləqdir")
                                           @Size(max = 36, message = "Növbə ID-si maksimum 36 simvol ola bilər")
                                           String shiftId,
                                           @NotNull(message = "Pul hərəkəti növü mütləqdir")
                                           CashMovementType movementType,
                                           @NotNull(message = "Məbləğ mütləqdir")
                                           @DecimalMin(value = "0.01", message = "Məbləğ sıfırdan böyük olmalıdır")
                                           @Digits(integer = 8, fraction = 2, message = "Məbləğ düzgün formatda deyil")
                                           BigDecimal amount,
                                           @NotBlank(message = "Səbəb mütləqdir")
                                           @Size(max = 255, message = "Səbəb maksimum 255 simvol ola bilər")
                                           String reason) {

}
