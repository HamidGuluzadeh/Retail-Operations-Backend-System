package com.retail.ops.pos.dto.response;

import com.retail.ops.pos.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;

public record SalePaymentResponseDto(String id,
                                     PaymentMethod paymentMethod,
                                     BigDecimal amount,
                                     BigDecimal tenderedAmount,
                                     BigDecimal changeAmount,
                                     String externalReference,
                                     Instant paidAt) {

}
