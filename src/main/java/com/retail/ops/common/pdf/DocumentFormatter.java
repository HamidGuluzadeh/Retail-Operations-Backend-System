package com.retail.ops.common.pdf;

import com.retail.ops.common.config.document.DocumentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * PDF şablonlarında ({@code ${fmt.*}}) istifadə olunan formatlaşdırma köməkçisi.
 */
@Component
@RequiredArgsConstructor
public class DocumentFormatter {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final DocumentProperties documentProperties;

    public String money(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Mənfi məbləği "−12.50" şəklində göstərir (kassa çıxışları, qaytarmalar üçün).
     */
    public String negativeMoney(BigDecimal amount) {
        if (amount == null || amount.signum() == 0) {
            return money(amount);
        }
        return "−" + money(amount.abs());
    }

    /**
     * İşarəli məbləğ: "+4.63" / "−4.63" / "0.00".
     */
    public String signedMoney(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        return amount.signum() > 0 ? "+" + money(amount) : negativeMoney(amount);
    }

    public String quantity(BigDecimal quantity) {
        if (quantity == null) {
            return "";
        }
        BigDecimal normalized = quantity.stripTrailingZeros();
        return (normalized.scale() < 0 ? normalized.setScale(0) : normalized).toPlainString();
    }

    public String percent(BigDecimal rate) {
        return rate == null ? "" : quantity(rate) + "%";
    }

    public String dateTime(Instant instant) {
        return instant == null ? "" : DATE_TIME.format(instant.atZone(documentProperties.getTimeZone()));
    }

    public String date(Instant instant) {
        return instant == null ? "" : DATE.format(instant.atZone(documentProperties.getTimeZone()));
    }

    public String now() {
        return dateTime(Instant.now());
    }

    public String orDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }
}
