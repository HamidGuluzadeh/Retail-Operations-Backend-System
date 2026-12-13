package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Satılmış, lakin yararsız (zədəli / müddəti bitmiş) halda geri qaytarılmış malın qeydiyyatı üçün sorğu.
 * Mal anbara daxil (qaytarma) və eyni anda silinmiş (zayi) kimi qeyd olunur: fiziki qalıq dəyişmir,
 * amma hər iki hərəkət audit üçün stok hərəkətləri jurnalında görünür.
 */
public record ReturnWriteOffRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                       @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                       String storeId,
                                       @NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                       @Size(max = 36, message = "Məhsul ID-si maksimum 36 simvol ola bilər")
                                       String productId,
                                       @NotNull(message = "Miqdar boş ola bilməz")
                                       @DecimalMin(value = "0.001", message = "Miqdar 0-dan böyük olmalıdır")
                                       @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                       BigDecimal quantity,
                                       @NotNull(message = "Vahid maya dəyəri boş ola bilməz")
                                       @DecimalMin(value = "0.00", message = "Vahid maya dəyəri mənfi ola bilməz")
                                       @Digits(integer = 3, fraction = 2, message = "Vahid maya dəyəri formatı düzgün deyil")
                                       BigDecimal unitCost,
                                       @NotNull(message = "Silinmə növü boş ola bilməz")
                                       StockMovementType writeOffType,
                                       @NotNull(message = "İstinad sənəd növü boş ola bilməz")
                                       StockReferenceType referenceType,
                                       @NotBlank(message = "İstinad sənəd ID-si boş ola bilməz")
                                       @Size(max = 36, message = "İstinad sənəd ID-si maksimum 36 simvol ola bilər")
                                       String referenceId,
                                       @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                       String reason) {

}
