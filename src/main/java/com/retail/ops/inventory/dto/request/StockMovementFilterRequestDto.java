package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.StockMovementType;
import com.retail.ops.inventory.model.StockReferenceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record StockMovementFilterRequestDto(@NotBlank(message = "Mağaza ID-si boş ola bilməz")
                                            @Size(max = 36, message = "Mağaza ID-si maksimum 36 simvol ola bilər")
                                            String storeId,
                                            @Size(max = 36, message = "Məhsul ID-si maksimum 36 simvol ola bilər")
                                            String productId,
                                            StockMovementType movementType,
                                            StockReferenceType referenceType,
                                            Instant fromDate,
                                            Instant toDate) {

}
