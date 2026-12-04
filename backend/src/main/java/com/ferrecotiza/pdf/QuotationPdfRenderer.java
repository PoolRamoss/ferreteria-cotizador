package com.ferrecotiza.pdf;

import com.ferrecotiza.quotation.QuotationDtos.ItemResponse;
import com.ferrecotiza.quotation.QuotationDtos.QuotationDetail;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Genera el PDF de una cotización (A4, logo vectorial ficticio, correlativo y validez). */
@Component
public class QuotationPdfRenderer {

    private static final Color BRAND = new Color(0x1F, 0x3A, 0x5F);
    private static final Color ACCENT = new Color(0xF2, 0x8C, 0x28);
    private static final Color MUTED = new Color(0x6B, 0x72, 0x80);
    private static final Color ZEBRA = new Color(0xF3, 0xF5, 0xF8);
    private static final Color LINE = new Color(0xD5, 0xDA, 0xE1);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BusinessProperties business;

    public QuotationPdfRenderer(BusinessProperties business) {
        this.business = business;
    }

    public byte[] render(QuotationDetail q) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 40, 56);
        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new Footer(q.number()));
            document.addTitle("Cotización " + q.number());
            document.addCreator("Cotizador para ferreterías");
            document.open();

            document.add(header(writer, q));
            document.add(spacer(14));
            document.add(customerBlock(q));
            document.add(spacer(14));
            document.add(itemsTable(q));
            document.add(spacer(10));
            document.add(totals(q));
            if (q.notes() != null && !q.notes().isBlank()) {
                document.add(spacer(14));
                document.add(new Paragraph("Observaciones", font(9, true, BRAND)));
                document.add(new Paragraph(q.notes(), font(9, false, Color.DARK_GRAY)));
            }
            document.add(spacer(16));
            document.add(new Paragraph("Esta cotización tiene una validez de 7 días calendario desde su fecha de "
                    + "emisión (hasta el " + DATE.format(q.validUntil()) + "). Precios en soles (S/). "
                    + "Los precios unitarios no incluyen IGV; el IGV (18 %) se detalla en el total. "
                    + "El stock se confirma al aceptar la cotización.", font(8, false, MUTED)));
            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF de la cotización", e);
        }
        return out.toByteArray();
    }

    private PdfPTable header(PdfWriter writer, QuotationDetail q) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{1.1f, 4.2f, 3.2f});
        table.setWidthPercentage(100);

        PdfPCell logo = cell(null);
        logo.setFixedHeight(56);
        logo.setCellEvent((cell, position, canvases) -> drawLogo(canvases[PdfPTable.BACKGROUNDCANVAS], position));
        table.addCell(logo);

        PdfPCell company = cell(null);
        company.setPaddingLeft(6);
        company.addElement(new Paragraph(business.name(), font(16, true, BRAND)));
        company.addElement(new Paragraph(business.tagline(), font(9, false, MUTED)));
        company.addElement(new Paragraph("RUC " + business.ruc() + "  ·  " + business.address()
                + "  ·  Tel. " + business.phone(), font(8, false, MUTED)));
        table.addCell(company);

        PdfPCell title = cell(null);
        title.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph label = new Paragraph("COTIZACIÓN", font(10, true, ACCENT));
        label.setAlignment(Element.ALIGN_RIGHT);
        Paragraph number = new Paragraph(q.number(), font(20, true, BRAND));
        number.setAlignment(Element.ALIGN_RIGHT);
        Paragraph dates = new Paragraph("Emisión: " + DATE.format(q.issuedAt()) + "\nVálida hasta: "
                + DATE.format(q.validUntil()), font(9, false, Color.DARK_GRAY));
        dates.setAlignment(Element.ALIGN_RIGHT);
        title.addElement(label);
        title.addElement(number);
        title.addElement(dates);
        table.addCell(title);
        return table;
    }

    /** Logo ficticio: cuadrado redondeado azul con una llave y un perno estilizados. */
    private void drawLogo(PdfContentByte canvas, Rectangle box) {
        float size = 50;
        float x = box.getLeft();
        float y = box.getTop() - size - 2;
        canvas.saveState();
        canvas.setColorFill(BRAND);
        canvas.roundRectangle(x, y, size, size, 9);
        canvas.fill();
        // hexágono (perno)
        canvas.setColorFill(ACCENT);
        float cx = x + size / 2, cy = y + size / 2, r = 15;
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(60 * i - 30);
            float px = cx + (float) (r * Math.cos(angle));
            float py = cy + (float) (r * Math.sin(angle));
            if (i == 0) canvas.moveTo(px, py); else canvas.lineTo(px, py);
        }
        canvas.closePath();
        canvas.fill();
        canvas.setColorFill(BRAND);
        canvas.circle(cx, cy, 6);
        canvas.fill();
        canvas.restoreState();
    }

    private PdfPTable customerBlock(QuotationDetail q) {
        PdfPTable table = new PdfPTable(new float[]{1f, 1f});
        table.setWidthPercentage(100);
        PdfPCell customer = boxCell();
        customer.addElement(new Paragraph("CLIENTE", font(8, true, MUTED)));
        customer.addElement(new Paragraph(q.customerName(), font(11, true, Color.BLACK)));
        customer.addElement(new Paragraph("Teléfono: " + q.customerPhone(), font(9, false, Color.DARK_GRAY)));
        table.addCell(customer);
        PdfPCell state = boxCell();
        state.addElement(new Paragraph("ESTADO", font(8, true, MUTED)));
        state.addElement(new Paragraph(statusLabel(q), font(11, true, Color.BLACK)));
        state.addElement(new Paragraph("Moneda: Soles (S/)", font(9, false, Color.DARK_GRAY)));
        table.addCell(state);
        return table;
    }

    private PdfPTable itemsTable(QuotationDetail q) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{0.5f, 4.2f, 1.2f, 1.1f, 1.4f, 0.9f, 1.6f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        table.setSplitLate(false);
        String[] heads = {"#", "Descripción", "Unidad", "Cant.", "P. unit.", "Dto.", "Importe"};
        for (int i = 0; i < heads.length; i++) {
            PdfPCell h = new PdfPCell(new Phrase(heads[i], font(8.5f, true, Color.WHITE)));
            h.setBackgroundColor(BRAND);
            h.setBorder(Rectangle.NO_BORDER);
            h.setPadding(6);
            h.setHorizontalAlignment(i == 1 ? Element.ALIGN_LEFT : i == 0 || i == 2 ? Element.ALIGN_CENTER : Element.ALIGN_RIGHT);
            table.addCell(h);
        }
        int n = 1;
        for (ItemResponse item : q.items()) {
            Color bg = n % 2 == 0 ? ZEBRA : Color.WHITE;
            table.addCell(body(String.valueOf(n), Element.ALIGN_CENTER, bg));
            table.addCell(body(item.productName(), Element.ALIGN_LEFT, bg));
            table.addCell(body(unitLabel(item.unit()), Element.ALIGN_CENTER, bg));
            table.addCell(body(quantity(item.quantity()), Element.ALIGN_RIGHT, bg));
            table.addCell(body(money(item.unitPrice()), Element.ALIGN_RIGHT, bg));
            table.addCell(body(item.discountPct().signum() == 0 ? "—" : percent(item.discountPct()),
                    Element.ALIGN_RIGHT, bg));
            table.addCell(body(money(item.lineTotal()), Element.ALIGN_RIGHT, bg));
            n++;
        }
        return table;
    }

    private PdfPTable totals(QuotationDetail q) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{1.2f, 1f});
        table.setWidthPercentage(46);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.setKeepTogether(true);
        totalRow(table, "Subtotal", "S/ " + money(q.subtotal()), false);
        totalRow(table, "IGV (" + q.igvRate().movePointRight(2).stripTrailingZeros().toPlainString() + " %)",
                "S/ " + money(q.igv()), false);
        totalRow(table, "TOTAL", "S/ " + money(q.total()), true);
        return table;
    }

    private void totalRow(PdfPTable table, String label, String value, boolean strong) {
        Color bg = strong ? BRAND : Color.WHITE;
        Color fg = strong ? Color.WHITE : Color.DARK_GRAY;
        PdfPCell l = new PdfPCell(new Phrase(label, font(strong ? 11 : 9.5f, strong, fg)));
        PdfPCell v = new PdfPCell(new Phrase(value, font(strong ? 12 : 9.5f, strong, fg)));
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        for (PdfPCell c : new PdfPCell[]{l, v}) {
            c.setBackgroundColor(bg);
            c.setPadding(strong ? 8 : 5);
            c.setBorder(Rectangle.BOTTOM);
            c.setBorderColor(LINE);
            table.addCell(c);
        }
    }

    // ---- utilidades ----

    private static PdfPCell cell(Phrase phrase) {
        PdfPCell c = phrase == null ? new PdfPCell() : new PdfPCell(phrase);
        c.setBorder(Rectangle.NO_BORDER);
        return c;
    }

    private static PdfPCell boxCell() {
        PdfPCell c = new PdfPCell();
        c.setBorderColor(LINE);
        c.setBorderWidth(0.8f);
        c.setPadding(9);
        return c;
    }

    private static PdfPCell body(String text, int align, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text, font(9, false, Color.BLACK)));
        c.setBackgroundColor(bg);
        c.setHorizontalAlignment(align);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(LINE);
        c.setPadding(6);
        return c;
    }

    private static Paragraph spacer(float height) {
        Paragraph p = new Paragraph(" ");
        p.setLeading(height);
        return p;
    }

    private static Font font(float size, boolean bold, Color color) {
        return new Font(Font.HELVETICA, size, bold ? Font.BOLD : Font.NORMAL, color);
    }

    static String money(BigDecimal value) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }

    private static String quantity(BigDecimal value) {
        return new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }

    private static String percent(BigDecimal value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US)).format(value) + " %";
    }

    private static String unitLabel(String unit) {
        return switch (unit) {
            case "UNIT" -> "Unidad";
            case "KG" -> "kg";
            case "BAG" -> "Bolsa";
            case "METER" -> "m";
            case "LITER" -> "Litro";
            case "GALLON" -> "Galón";
            case "BUCKET" -> "Balde";
            case "BOX" -> "Caja";
            case "ROLL" -> "Rollo";
            case "PAIR" -> "Par";
            case "SQUARE_METER" -> "m²";
            case "SHEET" -> "Plancha";
            default -> unit;
        };
    }

    private static String statusLabel(QuotationDetail q) {
        String base = switch (q.status()) {
            case DRAFT -> "Borrador";
            case SENT -> "Enviada";
            case ACCEPTED -> "Aceptada";
            case REJECTED -> "Rechazada";
        };
        return q.expired() ? base + " (vencida)" : base;
    }

    /** Pie de página con correlativo y numeración. */
    private static final class Footer extends PdfPageEventHelper {
        private final String number;
        private BaseFont base;

        Footer(String number) {
            this.number = number;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            try {
                if (base == null) {
                    base = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, false);
                }
            } catch (Exception e) {
                return;
            }
            PdfContentByte canvas = writer.getDirectContent();
            canvas.saveState();
            canvas.setColorStroke(LINE);
            canvas.moveTo(document.left(), 44);
            canvas.lineTo(document.right(), 44);
            canvas.stroke();
            canvas.restoreState();
            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("Cotización " + number, font(8, false, MUTED)), document.left(), 32, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), font(8, false, MUTED)), document.right(), 32, 0);
        }
    }
}
