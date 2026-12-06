package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DeductStockRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                    @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                    String storeId,
                                    @NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                    @Size(max = 36, message = "Məhsul ID-si maksimum 36 simvol ola bilər")
                                    String productId,
                                    @NotNull(message = "Çıxılan miqdar boş ola bilməz")
                                    @DecimalMin(value = "0.001", message = "Miqdar 0-dan böyük olmalıdır")
                                    @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                    BigDecimal quantity,
                                    @Size(max = 36, message = "Partiya ID-si maksimum 36 simvol ola bilər")
                                    String explicitBatchId,
                                    boolean consumeReservation,
                                    @NotNull(message = "Stok hərəkət növü boş ola bilməz")
                                    StockMovementType movementType,
                                    @NotNull(message = "İstinad sənəd növü boş ola bilməz")
                                    StockReferenceType referenceType,
                                    @Size(max = 36, message = "İstinad sənəd ID-si maksimum 36 simvol ola bilər")
                                    String referenceId,
                                    @Size(max = 1000, message = "Qeyd maksimum 1000 simvol ola bilər")
                                    String reason) {

}
