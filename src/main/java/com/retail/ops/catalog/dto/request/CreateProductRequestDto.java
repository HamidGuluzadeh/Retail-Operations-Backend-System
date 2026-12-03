package com.retail.ops.catalog.dto.request;

import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.UnitOfMeasure;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CreateProductRequestDto(@NotBlank(message = "SKU kodu boş ola bilməz")
                                      @Size(min = 3, max = 50, message = "SKU kodu 3 ilə 50 simvol arasında olmalıdır")
                                      String sku,
                                      @NotBlank(message = "Məhsul adı boş ola bilməz")
                                      @Size(min = 2, max = 200, message = "Məhsul adı 2 ilə 200 simvol arasında olmalıdır")
                                      String name,
                                      @Size(max = 500, message = "Təsvir ən çox 500 simvol ola bilər")
                                      String description,
                                      @NotBlank(message = "Kateqoriya ID-si boş ola bilməz")
                                      String categoryId,
                                      @Size(max = 100, message = "Brend adı ən çox 100 simvol ola bilər")
                                      String brand,
                                      @NotNull(message = "Ölçü vahidi seçilməlidir")
                                      UnitOfMeasure unitOfMeasure,
                                      @NotNull(message = "Saxlama şəraiti seçilməlidir")
                                      StorageCondition storageCondition,
                                      @Positive(message = "Yararlılıq müddəti müsbət gün sayı olmalıdır")
                                      Integer shelfLifeDays,
                                      @NotNull(message = "ƏDV dərəcəsi boş ola bilməz")
                                      @DecimalMin(value = "0.00", message = "ƏDV dərəcəsi 0.00%-dən az ola bilməz")
                                      @DecimalMax(value = "99.99", message = "ƏDV dərəcəsi 99.99%-dən çox ola bilməz")
                                      @Digits(integer = 2, fraction = 2, message = "ƏDV dərəcəsi maksimum 2 tam və 2 onluq rəqəmdən ibarət olmalıdır")
                                      BigDecimal vatRate,
                                      @NotNull(message = "Maya dəyəri boş ola bilməz")
                                      @DecimalMin(value = "0.0001", message = "Maya dəyəri 0.0001-dən kiçik ola bilməz")
                                      @DecimalMax(value = "999.9999", message = "Maya dəyəri 999.9999-dan böyük ola bilməz")
                                      @Digits(integer = 3, fraction = 4, message = "Maya dəyəri maksimum 3 tam və 4 onluq rəqəmdən ibarət olmalıdır")
                                      BigDecimal costPrice,
                                      @NotNull(message = "Baza satış qiyməti boş ola bilməz")
                                      @DecimalMin(value = "0.01", message = "Baza satış qiyməti 0.01-dən kiçik ola bilməz")
                                      @DecimalMax(value = "999.99", message = "Baza satış qiyməti 999.99-dan böyük ola bilməz")
                                      @Digits(integer = 3, fraction = 2, message = "Baza satış qiyməti maksimum 3 tam və 2 onluq rəqəmdən ibarət olmalıdır")
                                      BigDecimal baseSellingPrice,
                                      List<@Valid AddBarcodeRequestDto> barcodes) {

}
