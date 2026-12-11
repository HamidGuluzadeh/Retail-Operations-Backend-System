package com.retail.ops.pos.dto.request;

import com.retail.ops.pos.model.PaymentMethod;
import com.retail.ops.pos.model.ReturnReason;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateSaleReturnRequestDto(@NotBlank(message = "Orijinal satış çeki ID-si mütləqdir")
                                         @Size(max = 36, message = "Orijinal satış çeki ID-si maksimum 36 simvol ola bilər")
                                         String originalTransactionId,
                                         @NotBlank(message = "Növbə ID-si mütləqdir")
                                         @Size(max = 36, message = "Növbə ID-si maksimum 36 simvol ola bilər")
                                         String shiftId,
                                         @NotNull(message = "Geri ödəmə üsulu mütləqdir")
                                         PaymentMethod refundMethod,
                                         @NotNull(message = "Qaytarma səbəbi mütləqdir")
                                         ReturnReason reason,
                                         @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                         String notes,
                                         @NotEmpty(message = "Qaytarmada ən azı bir məhsul olmalıdır")
                                         List<@Valid SaleReturnItemRequestDto> items) {

}
