package com.retail.ops.pos.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VoidSaleRequestDto(@NotBlank(message = "Ləğvetmə səbəbi mütləqdir")
                                 @Size(max = 255, message = "Ləğvetmə səbəbi maksimum 255 simvol ola bilər")
                                 String reason) {

}
