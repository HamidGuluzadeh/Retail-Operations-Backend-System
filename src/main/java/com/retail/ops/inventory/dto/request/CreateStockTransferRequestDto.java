package com.retail.ops.inventory.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateStockTransferRequestDto(@NotBlank(message = "Göndərən mağaza ID-si boş ola bilməz")
                                            @Size(max = 36)
                                            String sourceStoreId,
                                            @NotBlank(message = "Qəbul edən mağaza ID-si boş ola bilməz")
                                            @Size(max = 36)
                                            String targetStoreId,
                                            @Size(max = 1000, message = "Qeyd maksimum 1000 simvol ola bilər")
                                            String notes,
                                            @NotEmpty(message = "Transfer sənədində ən azı 1 məhsul olmalıdır")
                                            List<@Valid StockTransferItemRequestDto> items) {

}
