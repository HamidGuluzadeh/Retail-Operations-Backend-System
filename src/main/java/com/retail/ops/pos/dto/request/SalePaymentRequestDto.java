package com.retail.ops.pos.dto.request;

import com.retail.ops.pos.model.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SalePaymentRequestDto(@NotNull(message = "Ödəniş üsulu mütləqdir")
                                    PaymentMethod paymentMethod,
                                    @NotNull(message = "Ödəniş məbləği mütləqdir")
                                    @DecimalMin(value = "0.01", message = "Ödəniş məbləği sıfırdan böyük olmalıdır")
                                    @Digits(integer = 8, fraction = 2, message = "Ödəniş məbləği düzgün formatda deyil")
                                    BigDecimal amount,
                                    @DecimalMin(value = "0.01", message = "Təqdim olunan məbləğ sıfırdan böyük olmalıdır")
                                    @Digits(integer = 8, fraction = 2, message = "Təqdim olunan məbləğ düzgün formatda deyil")
                                    BigDecimal tenderedAmount,
                                    @Size(max = 100, message = "Xarici istinad nömrəsi maksimum 100 simvol ola bilər")
                                    String externalReference) {

}
