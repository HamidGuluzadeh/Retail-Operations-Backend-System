package com.retail.ops.supply.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateGoodsReceiptRequestDto(@NotBlank(message = "Alış sifarişi ID boş ola bilməz")
                                           String purchaseOrderId,
                                           @Size(max = 64, message = "Faktura nömrəsi maksimum 64 simvol ola bilər")
                                           String supplierInvoiceNumber,
                                           @NotNull(message = "Qəbul tarixi boş ola bilməz")
                                           LocalDate receivedDate,
                                           String notes,
                                           @NotEmpty(message = "Mal qəbulu aktında ən azı 1 məhsul sətri olmalıdır")
                                           @Valid
                                           List<GoodsReceiptItemRequestDto> items) {

}
