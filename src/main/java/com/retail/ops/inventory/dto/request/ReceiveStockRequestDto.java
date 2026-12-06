package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiveStockRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                     @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                     String storeId,
                                     @NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                     @Size(max = 36, message = "Məhsul ID-si maksimum 36 simvol ola bilər")
                                     String productId,
                                     @NotNull(message = "Qəbul edilən miqdar boş ola bilməz")
                                     @DecimalMin(value = "0.001", message = "Miqdar 0-dan böyük olmalıdır")
                                     @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                     BigDecimal quantity,
                                     @NotNull(message = "Vahid maya dəyəri boş ola bilməz")
                                     @DecimalMin(value = "0.00", message = "Vahid maya dəyəri mənfi ola bilməz")
                                     @Digits(integer = 3, fraction = 2, message = "Vahid maya dəyəri formatı düzgün deyil")
                                     BigDecimal unitCost,
                                     @Size(max = 60, message = "Partiya nömrəsi maksimum 60 simvol ola bilər")
                                     String batchNumber,
                                     LocalDate manufactureDate,
                                     LocalDate expiryDate,
                                     @NotNull(message = "Stok hərəkət növü boş ola bilməz")
                                     StockMovementType movementType,
                                     @NotNull(message = "İstinad sənəd növü boş ola bilməz")
                                     StockReferenceType referenceType,
                                     @Size(max = 36, message = "İstinad sənəd ID-si maksimum 36 simvol ola bilər")
                                     String referenceId,
                                     @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                     String reason) {

}
