package com.retail.ops.catalog.dto.request;

import com.retail.ops.catalog.model.BarcodeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddBarcodeRequestDto(@NotBlank(message = "Barkod boş ola bilməz")
                                   @Size(min = 4, max = 50, message = "Barkod 4 ilə 50 simvol arasında olmalıdır")
                                   String barcode,
                                   @NotNull(message = "Barkod tipi seçilməlidir")
                                   BarcodeType barcodeType,
                                   Boolean isPrimary) {

}
