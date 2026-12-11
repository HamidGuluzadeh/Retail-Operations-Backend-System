package com.retail.ops.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SaleItemRequestDto(@Size(max = 36, message = "Mağaza məhsul ID-si maksimum 36 simvol ola bilər")
                                 String storeProductId,
                                 @Size(max = 64, message = "Barkod maksimum 64 simvol ola bilər")
                                 String barcode,
                                 @NotNull(message = "Miqdar mütləqdir")
                                 @DecimalMin(value = "0.001", message = "Miqdar sıfırdan böyük olmalıdır")
                                 @Digits(integer = 7, fraction = 3, message = "Miqdar düzgün formatda deyil")
                                 BigDecimal quantity,
                                 @DecimalMin(value = "0.00", message = "Endirim məbləği mənfi ola bilməz")
                                 @Digits(integer = 6, fraction = 2, message = "Endirim məbləği düzgün formatda deyil")
                                 BigDecimal discountAmount) {

}
