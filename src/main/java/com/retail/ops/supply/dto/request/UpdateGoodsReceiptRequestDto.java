package com.retail.ops.supply.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateGoodsReceiptRequestDto(@Size(max = 64, message = "Qaimə/faktura nömrəsi maksimum 64 simvol ola bilər")
                                           String supplierInvoiceNumber,
                                           @NotNull(message = "Qəbul tarixi boş ola bilməz")
                                           LocalDate receivedDate,
                                           String notes) {

}
