package com.retail.ops.pos.dto.response;

import com.retail.ops.catalog.model.UnitOfMeasure;
import com.retail.ops.pos.model.ReturnDisposition;

import java.math.BigDecimal;

public record SaleReturnItemResponseDto(String id,
                                        String saleItemId,
                                        String productId,
                                        String productSku,
                                        String productName,
                                        UnitOfMeasure unitOfMeasure,
                                        BigDecimal quantity,
                                        BigDecimal refundAmount,
                                        ReturnDisposition disposition) {

}
