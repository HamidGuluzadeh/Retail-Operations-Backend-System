package com.retail.ops.catalog.dto.request;

import com.retail.ops.catalog.model.StorageCondition;
import com.retail.ops.catalog.model.UnitOfMeasure;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record UpdateProductRequestDto(@Size(min = 2, max = 200, message = "Məhsul adı 2 ilə 200 simvol arasında olmalıdır")
                                      String name,
                                      @Size(max = 500, message = "Təsvir ən çox 500 simvol ola bilər")
                                      String description,
                                      String categoryId,
                                      @Size(max = 100, message = "Brend adı ən çox 100 simvol ola bilər")
                                      String brand,
                                      UnitOfMeasure unitOfMeasure,
                                      StorageCondition storageCondition,
                                      @Positive(message = "Yararlılıq müddəti müsbət gün sayı olmalıdır")
                                      Integer shelfLifeDays,
                                      @DecimalMin(value = "0.00", message = "ƏDV dərəcəsi 0.00%-dən az ola bilməz")
                                      @DecimalMax(value = "99.99", message = "ƏDV dərəcəsi 99.99%-dən çox ola bilməz")
                                      @Digits(integer = 2, fraction = 2, message = "ƏDV dərəcəsi maksimum 2 tam və 2 onluq rəqəmdən ibarət olmalıdır")
                                      BigDecimal vatRate) {

}
