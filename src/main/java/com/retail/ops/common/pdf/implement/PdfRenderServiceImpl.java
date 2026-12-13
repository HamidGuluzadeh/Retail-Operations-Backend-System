package com.retail.ops.common.pdf.implement;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.PageSizeUnits;
import com.openhtmltopdf.pdfboxout.PdfBoxRenderer;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.retail.ops.common.pdf.PaperFormat;
import com.retail.ops.common.pdf.PdfRenderService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;

@Service
public class PdfRenderServiceImpl implements PdfRenderService {

    private static final String TEMPLATE_PREFIX = "pdf/";
    private static final String FONT_FAMILY = "DejaVu Sans";
    private static final Locale DOCUMENT_LOCALE = Locale.forLanguageTag("az");
    private static final float MM_PER_POINT = 25.4f / 72f;
    /**
     * Lent kağızı üçün məzmun hündürlüyünü ölçmək məqsədilə istifadə olunan müvəqqəti səhifə hündürlüyü.
     */
    private static final float ROLL_MEASURE_HEIGHT_MM = 5000f;
    private static final float ROLL_MIN_HEIGHT_MM = 60f;
    private static final float ROLL_SAFETY_MM = 2f;

    private final ITemplateEngine templateEngine;
    private final byte[] regularFont;
    private final byte[] boldFont;

    public PdfRenderServiceImpl(ITemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
        this.regularFont = readClasspathResource("fonts/DejaVuSans.ttf");
        this.boldFont = readClasspathResource("fonts/DejaVuSans-Bold.ttf");
    }

    @Override
    public byte[] render(String templateName, Map<String, Object> variables, PaperFormat paperFormat) {
        Context context = new Context(DOCUMENT_LOCALE, variables);
        context.setVariable("paper", paperFormat);
        String html = templateEngine.process(TEMPLATE_PREFIX + templateName, context);

        float pageHeightMm = paperFormat.isRoll()
                ? measureRollHeightMm(html, paperFormat)
                : paperFormat.getHeightMm();
        return renderPdf(html, paperFormat.getWidthMm(), pageHeightMm);
    }

    /**
     * Lent kağızında səhifə bölünməsi olmamalıdır: sənəd əvvəlcə çox hündür səhifədə yerləşdirilir,
     * məzmunun real hündürlüyü ölçülür və PDF məhz o hündürlükdə yaradılır.
     */
    private float measureRollHeightMm(String html, PaperFormat paperFormat) {
        try (PdfBoxRenderer renderer = createBuilder(html, paperFormat.getWidthMm(), ROLL_MEASURE_HEIGHT_MM)
                .buildPdfRenderer()) {
            renderer.layout();
            float contentHeightMm = renderer.getRootBox().getHeight() / renderer.getDotsPerPoint() * MM_PER_POINT;
            float totalHeightMm = contentHeightMm + 2 * paperFormat.getMarginMm() + ROLL_SAFETY_MM;
            return Math.max(ROLL_MIN_HEIGHT_MM, (float) Math.ceil(totalHeightMm));
        }
    }

    private byte[] renderPdf(String html, float widthMm, float heightMm) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            createBuilder(html, widthMm, heightMm).toStream(output).run();
        } catch (IOException e) {
            throw new UncheckedIOException("PDF sənədi yaradıla bilmədi", e);
        }
        return output.toByteArray();
    }

    private PdfRendererBuilder createBuilder(String html, float widthMm, float heightMm) {
        return new PdfRendererBuilder()
                .useDefaultPageSize(widthMm, heightMm, PageSizeUnits.MM)
                .useFont(() -> new ByteArrayInputStream(regularFont), FONT_FAMILY, 400, FontStyle.NORMAL, true)
                .useFont(() -> new ByteArrayInputStream(boldFont), FONT_FAMILY, 700, FontStyle.NORMAL, true)
                .withHtmlContent(html, null);
    }

    private static byte[] readClasspathResource(String path) {
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return input.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Şrift faylı oxuna bilmədi: " + path, e);
        }
    }
}
