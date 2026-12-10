package com.retail.ops.supply.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GoodsReceiptItemRequestDto(@NotBlank(message = "Alış sifarişi sətrinin ID-si boş ola bilməz")
                                         String purchaseOrderItemId,
                                         @Size(max = 64, message = "Partiya nömrəsi maksimum 64 simvol ola bilər")
                                         String batchNumber,
                                         LocalDate manufactureDate,
                                         LocalDate expiryDate,
                                         @NotNull(message = "Qəbul edilən miqdar boş ola bilməz")
                                         @Positive(message = "Qəbul edilən miqdar 0-dan böyük olmalıdır")
                                         @Digits(integer = 7, fraction = 3, message = "Miqdar formatı yanlışdır (maksimum 7 tam, 3 kəsr rəqəm)")
                                         BigDecimal receivedQuantity,
                                         @NotNull(message = "Vahid maya dəyəri boş ola bilməz")
                                         @Positive(message = "Vahid maya dəyəri 0-dan böyük olmalıdır")
                                         @Digits(integer = 4, fraction = 2, message = "Maya dəyəri formatı yanlışdır (maksimum 4 tam, 2 kəsr rəqəm)")
                                         BigDecimal unitCost) {

}
