package com.retail.ops.pos.dto.projection;

import com.retail.ops.pos.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Ödəniş üsuluna görə əməliyyat sayı və məbləğ cəmi (Z-hesabat üçün).
 */
public record PaymentMethodSummary(PaymentMethod paymentMethod,
                                   Long operationCount,
                                   BigDecimal amount) {

}
