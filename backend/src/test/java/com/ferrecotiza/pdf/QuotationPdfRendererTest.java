package com.ferrecotiza.pdf;

import com.ferrecotiza.quotation.QuotationDtos.ItemResponse;
import com.ferrecotiza.quotation.QuotationDtos.QuotationDetail;
import com.ferrecotiza.quotation.QuotationStatus;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class QuotationPdfRendererTest {

    private final QuotationPdfRenderer renderer = new QuotationPdfRenderer(new BusinessProperties(
            "Ferretería El Constructor", "Materiales", "20000000001", "Av. Los Andes 123, Lima", "(01) 555-0100"));

    private QuotationDetail quote(int lines) {
        List<ItemResponse> items = new ArrayList<>();
        for (int i = 1; i <= lines; i++) {
            items.add(new ItemResponse((long) i, (long) i, "Producto de prueba número " + i, "BAG",
                    new BigDecimal("32.90"), new BigDecimal("10"), i == 1 ? new BigDecimal("10") : BigDecimal.ZERO,
                    new BigDecimal("296.10")));
        }
        return new QuotationDetail(1L, "COT-0042", QuotationStatus.SENT, 7L, "Constructora Ñandú S.A.C.",
                "987654321", LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 11), false, "Entrega en obra, Jr. Cañete 45",
                items, new BigDecimal("1234.50"), new BigDecimal("0.18"), new BigDecimal("222.21"),
                new BigDecimal("1456.71"), null);
    }

    private String text(byte[] pdf) throws Exception {
        PdfReader reader = new PdfReader(pdf);
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        StringBuilder all = new StringBuilder();
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            all.append(extractor.getTextFromPage(page)).append('\n');
        }
        return all.toString();
    }

    @Test
    void producesAValidPdfWithNumberCustomerAndTotals() throws Exception {
        byte[] pdf = renderer.render(quote(3));
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        String text = text(pdf);
        assertThat(text).contains("COT-0042", "Constructora Ñandú S.A.C.", "987654321",
                "04/12/2026", "11/12/2026", "Ferretería El Constructor",
                "1,234.50", "222.21", "1,456.71", "IGV (18 %)", "validez de 7 días");
    }

    @Test
    void longQuotationsSpanSeveralPagesWithFooter() throws Exception {
        byte[] pdf = renderer.render(quote(60));
        PdfReader reader = new PdfReader(pdf);
        assertThat(reader.getNumberOfPages()).isGreaterThan(1);
        assertThat(text(pdf)).contains("Página 1", "Página 2", "Producto de prueba número 60");
    }
}
