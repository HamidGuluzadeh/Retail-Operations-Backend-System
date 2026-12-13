package com.retail.ops.common.pdf;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/**
 * PDF sənədlərini HTTP cavabına çevirən köməkçi.
 */
public final class PdfResponses {

    private PdfResponses() {
    }

    /**
     * @param download {@code true} olduqda brauzer faylı endirir, əks halda PDF brauzerdə açılır (çap üçün).
     */
    public static ResponseEntity<byte[]> of(PdfDocument document, boolean download) {
        ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(document.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentLength(document.content().length)
                .body(document.content());
    }
}
