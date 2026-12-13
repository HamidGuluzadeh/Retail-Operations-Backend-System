package com.retail.ops.pos.dto.projection;

import com.retail.ops.pos.model.SaleStatus;

import java.math.BigDecimal;

/**
 * Növbə üzrə satışların statusa görə cəmi (Z-hesabat üçün).
 */
public record SaleStatusSummary(SaleStatus status,
                                Long transactionCount,
                                BigDecimal grandTotal,
                                BigDecimal discountAmount,
                                BigDecimal taxAmount) {

}
