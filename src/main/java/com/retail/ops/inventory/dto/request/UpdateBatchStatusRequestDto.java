package com.retail.ops.inventory.dto.request;

import com.retail.ops.inventory.model.BatchStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateBatchStatusRequestDto(@NotNull(message = "Partiya statusu boş ola bilməz")
                                          BatchStatus status,
                                          @Size(max = 1000, message = "Qeyd maksimum 1000 simvol ola bilər")
                                          String reason) {

}
