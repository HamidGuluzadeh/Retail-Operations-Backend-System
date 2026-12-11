package com.retail.ops.pos.dto.request;

import com.retail.ops.pos.model.ReturnDisposition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SaleReturnItemRequestDto(@NotBlank(message = "Satış sətri ID-si mütləqdir")
                                       @Size(max = 36, message = "Satış sətri ID-si maksimum 36 simvol ola bilər")
                                       String saleItemId,
                                       @NotNull(message = "Qaytarılan miqdar mütləqdir")
                                       @DecimalMin(value = "0.001", message = "Qaytarılan miqdar sıfırdan böyük olmalıdır")
                                       @Digits(integer = 7, fraction = 3, message = "Qaytarılan miqdar düzgün formatda deyil")
                                       BigDecimal quantity,
                                       @NotNull(message = "Qaytarma vəziyyəti mütləqdir")
                                       ReturnDisposition disposition) {

}
