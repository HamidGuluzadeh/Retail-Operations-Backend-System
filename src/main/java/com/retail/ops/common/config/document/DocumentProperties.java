package com.retail.ops.common.config.document;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

/**
 * PDF sənədlərinin (çek, qaytarma qəbzi, Z-hesabat) ümumi parametrləri.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.documents")
public class DocumentProperties {

    /**
     * Sənədlərdə tarix/saatın göstərildiyi saat qurşağı.
     */
    private ZoneId timeZone = ZoneId.of("Asia/Baku");

    /**
     * Sənədlərin başlığında mağaza adının üstündə göstərilən şirkət adı (boş ola bilər).
     */
    private String companyName;

    /**
     * Satış çekinin sonunda göstərilən mətn.
     */
    private String receiptFooter = "Alış-verişiniz üçün təşəkkür edirik!";

}
