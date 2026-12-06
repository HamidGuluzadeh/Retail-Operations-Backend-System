package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AdjustStockRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                    @Size(max = 36)
                                    String storeId,
                                    @NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                    @Size(max = 36)
                                    String productId,
                                    @Size(max = 60, message = "Partiya nömrəsi maksimum 60 simvol ola bilər")
                                    String batchNumber,
                                    LocalDate manufactureDate,
                                    LocalDate expiryDate,
                                    @NotNull(message = "Hərəkət növü boş ola bilməz")
                                    StockMovementType movementType,
                                    @NotNull(message = "Miqdar boş ola bilməz")
                                    @DecimalMin(value = "0.001", message = "Miqdar 0-dan böyük olmalıdır")
                                    @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil (maksimum 3 tam, 3 kəsr rəqəm)")
                                    BigDecimal quantity,
                                    @DecimalMin(value = "0.00", message = "Vahid maya dəyəri mənfi ola bilməz")
                                    @Digits(integer = 3, fraction = 2, message = "Vahid maya dəyəri formatı düzgün deyil (maksimum 3 tam, 2 kəsr rəqəm)")
                                    BigDecimal unitCost,
                                    @NotBlank(message = "Korreksiya və ya silinmə səbəbi mütləq qeyd edilməlidir")
                                    @Size(max = 500, message = "Səbəb maksimum 500 simvol ola bilər")
                                    String reason) {

}
