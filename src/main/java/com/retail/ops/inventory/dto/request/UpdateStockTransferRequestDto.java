package com.retail.ops.inventory.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateStockTransferRequestDto(@Size(max = 500, message = "Qeyd maksimum 500 simvol ola bilər")
                                            String notes) {

}
