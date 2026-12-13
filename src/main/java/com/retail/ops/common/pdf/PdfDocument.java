package com.retail.ops.common.pdf;

/**
 * Hazırlanmış PDF sənədi: endirmə zamanı istifadə olunan fayl adı və məzmun.
 */
public record PdfDocument(String fileName, byte[] content) {

}
