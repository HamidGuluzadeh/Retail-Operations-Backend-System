package com.retail.ops.pos.dto.request;

import com.retail.ops.pos.model.RegisterStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateCashRegisterRequestDto(@NotBlank(message = "Kassa kodu mütləqdir")
                                           @Size(max = 30, message = "Kassa kodu maksimum 30 simvol ola bilər")
                                           String registerCode,
                                           @NotBlank(message = "Kassa adı mütləqdir")
                                           @Size(max = 100, message = "Kassa adı maksimum 100 simvol ola bilər")
                                           String name,
                                           @Size(max = 64, message = "Fiskal seriya nömrəsi maksimum 64 simvol ola bilər")
                                           String fiscalSerialNumber,
                                           @NotNull(message = "Kassa statusu mütləqdir")
                                           RegisterStatus status) {

}
