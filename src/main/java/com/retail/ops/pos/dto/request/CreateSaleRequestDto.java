package com.retail.ops.pos.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CreateSaleRequestDto(@NotBlank(message = "Mağaza ID-si mütləqdir")
                                   @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                   String storeId,
                                   @NotBlank(message = "Növbə ID-si mütləqdir")
                                   @Size(max = 36, message = "Növbə ID-si maksimum 36 simvol ola bilər")
                                   String shiftId,
                                   @DecimalMin(value = "0.00", message = "Endirim məbləği mənfi ola bilməz")
                                   @Digits(integer = 8, fraction = 2, message = "Endirim məbləği düzgün formatda deyil")
                                   BigDecimal discountAmount,
                                   @Size(max = 100, message = "Fiskal çek ID-si maksimum 100 simvol ola bilər")
                                   String fiscalReceiptId,
                                   @NotEmpty(message = "Satışda ən azı bir məhsul olmalıdır")
                                   List<@Valid SaleItemRequestDto> items,
                                   @NotEmpty(message = "Satışda ən azı bir ödəniş olmalıdır")
                                   List<@Valid SalePaymentRequestDto> payments) {

}
