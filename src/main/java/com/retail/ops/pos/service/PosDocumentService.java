package com.retail.ops.pos.service;

import com.retail.ops.common.pdf.PaperFormat;
import com.retail.ops.common.pdf.PdfDocument;

public interface PosDocumentService {

    PdfDocument generateSaleReceipt(String transactionId, PaperFormat paperFormat);

    PdfDocument generateReturnSlip(String returnId, PaperFormat paperFormat);

    PdfDocument generateShiftReport(String shiftId, PaperFormat paperFormat);

}
