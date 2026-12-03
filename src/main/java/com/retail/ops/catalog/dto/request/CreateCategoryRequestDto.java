package com.retail.ops.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequestDto(@NotBlank(message = "Kateqoriya kodu boş ola bilməz")
                                       @Size(min = 2, max = 30, message = "Kateqoriya kodu 2 ilə 30 simvol arasında olmalıdır")
                                       String code,
                                       @NotBlank(message = "Kateqoriya adı boş ola bilməz")
                                       @Size(min = 2, max = 120, message = "Kateqoriya adı 2 ilə 120 simvol arasında olmalıdır")
                                       String name,
                                       String parentId) {

}
