package com.retail.ops.inventory.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReceiveStockTransferRequestDto(@NotEmpty(message = "Qəbul edilən məhsul sətirləri boş ola bilməz")
                                             List<@Valid ReceiveTransferItemRequestDto> items) {

}
