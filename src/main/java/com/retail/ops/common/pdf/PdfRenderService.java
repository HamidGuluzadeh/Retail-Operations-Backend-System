package com.retail.ops.common.pdf;

import java.util.Map;

public interface PdfRenderService {

    /**
     * {@code templates/pdf/} qovluğundakı Thymeleaf şablonunu verilmiş məlumatlarla doldurub PDF-ə çevirir.
     *
     * @param templateName şablonun adı (məs. {@code "sale-receipt"})
     * @param variables    şablon dəyişənləri
     * @param paperFormat  kağız formatı
     */
    byte[] render(String templateName, Map<String, Object> variables, PaperFormat paperFormat);

}
