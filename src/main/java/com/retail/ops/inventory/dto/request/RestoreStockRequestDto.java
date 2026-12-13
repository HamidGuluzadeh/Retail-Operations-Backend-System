package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Əvvəllər məxaric edilmiş stokun, məxaric zamanı istifadə olunmuş partiyalara geri yazılması üçün sorğu.
 * Mənbə sənəd (məs. POS satışı) üzrə partiya-bölgüsü stok hərəkətlərindən oxunur; eyni mənbəyə aid
 * əvvəlki bərpa sənədləri ({@code priorRestoreReferenceIds}) artıq qaytarılmış miqdarın hesablanmasında nəzərə alınır.
 */
public record RestoreStockRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                     @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                     String storeId,
                                     @NotBlank(message = "Məhsul ID-si boş ola bilməz")
                                     @Size(max = 36, message = "Məhsul ID-si maksimum 36 simvol ola bilər")
                                     String productId,
                                     @NotNull(message = "Bərpa edilən miqdar boş ola bilməz")
                                     @DecimalMin(value = "0.001", message = "Miqdar 0-dan böyük olmalıdır")
                                     @Digits(integer = 3, fraction = 3, message = "Miqdar formatı düzgün deyil")
                                     BigDecimal quantity,
                                     @NotNull(message = "Mənbə sənəd növü boş ola bilməz")
                                     StockReferenceType sourceReferenceType,
                                     @NotBlank(message = "Mənbə sənəd ID-si boş ola bilməz")
                                     @Size(max = 36, message = "Mənbə sənəd ID-si maksimum 36 simvol ola bilər")
                                     String sourceReferenceId,
                                     List<String> priorRestoreReferenceIds,
                                     @NotNull(message = "Stok hərəkət növü boş ola bilməz")
                                     StockMovementType movementType,
                                     @NotNull(message = "İstinad sənəd növü boş ola bilməz")
                                     StockReferenceType referenceType,
                                     @NotBlank(message = "İstinad sənəd ID-si boş ola bilməz")
                                     @Size(max = 36, message = "İstinad sənəd ID-si maksimum 36 simvol ola bilər")
                                     String referenceId,
                                     @Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                     String reason) {

}
