package com.retail.ops.catalog.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateCategoryRequestDto(@Size(min = 2, max = 120, message = "Kateqoriya adı 2 ilə 120 simvol arasında olmalıdır")
                                       String name,
                                       String parentId) {

}
