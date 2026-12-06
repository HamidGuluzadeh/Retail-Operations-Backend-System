package com.retail.ops.inventory.dto.request;

import jakarta.validation.Valid;

import java.util.List;

public record ShipStockTransferRequestDto(List<@Valid ShipTransferItemRequestDto> items) {

}
