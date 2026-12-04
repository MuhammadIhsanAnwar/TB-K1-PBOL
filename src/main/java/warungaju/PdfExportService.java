package warungaju;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/** Layanan ekspor PDF dengan tata letak kop, periode, tabel rapi, dan ringkasan total. */
final class PdfExportService {
    private static final Color BRAND_RED = new Color(180, 55, 48);
    private static final Color HEADER_TEXT = Color.WHITE;
    private static final Color TEXT_DARK = new Color(45, 34, 29);
    private static final Color TEXT_MUTED = new Color(115, 98, 90);
    private static final Color ROW_ALT = new Color(250, 247, 243);
    private static final Color SUMMARY_BG = new Color(246, 239, 234);
    private static final Color BORDER_COLOR = new Color(220, 208, 198);

    private PdfExportService() { }

    static void laporan(File file, List<Laporan> reports) throws IOException {
        laporan(file, reports, "Semua Periode");
    }

    static void laporan(File file, List<Laporan> reports, String periode) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (Laporan report : reports) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                float width = page.getMediaBox().getWidth();
                float height = page.getMediaBox().getHeight();
                float margin = 42f;
                float tableWidth = width - 2 * margin;
                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    float y = drawHeader(cs, margin, height - 44f, tableWidth,
                        report.judul(), periode, report.baris().size() + " baris ringkasan");
                    float[] colWidths = {tableWidth * 0.62f, tableWidth * 0.38f};
                    boolean[] rightAlign = {false, true};
                    y = drawTableHeader(cs, margin, y, colWidths,
                        new String[]{"Komponen Laporan", "Nilai"}, 24f);
                    List<Laporan.Baris> baris = report.baris();
                    for (int i = 0; i < baris.size(); i++) {
                        Laporan.Baris line = baris.get(i);
                        Color bg = line.penekanan ? SUMMARY_BG : (i % 2 == 1 ? ROW_ALT : Color.WHITE);
                        PDFont font = line.penekanan ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA;
                        y = drawTableRow(cs, margin, y, colWidths, rightAlign,
                            new String[]{clean(line.label), clean(UI.money(line.nilai))},
                            24f, bg, font, line.penekanan ? BRAND_RED : TEXT_DARK);
                    }
                    drawFooter(cs, margin, 26f, tableWidth, 1, 1);
                }
            }
            document.save(file);
        }
    }

    static void transaksi(File file, List<Transaksi> data, String periode) throws IOException {
        double totalPemasukan = 0;
        double totalPengeluaran = 0;
        double totalHpp = 0;
        List<String[]> rows = new ArrayList<>();
        for (Transaksi t : data) {
            if (Transaksi.PEMASUKAN.equals(t.getJenis())) {
                totalPemasukan += t.getNominal();
            } else if (Transaksi.PENGELUARAN.equals(t.getJenis())) {
                totalPengeluaran += t.getNominal();
            }
            totalHpp += t.getHpp();
            String produkInfo = t.getProduk().isEmpty() ? "-"
                : (t.getJumlahProduk() > 0 ? t.getProduk() + " (" + t.getJumlahProduk() + ")" : t.getProduk());
            rows.add(new String[]{
                t.getTanggal().toString(),
                t.getJenis(),
                t.getKategori(),
                produkInfo,
                UI.money(t.getNominal()),
                t.getHpp() > 0 ? UI.money(t.getHpp()) : "-",
                t.getKeterangan().isEmpty() ? "-" : t.getKeterangan()
            });
        }

        PDRectangle landscapeA4 = new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());
        String[] headers = {"Tanggal", "Jenis", "Kategori", "Produk (Jml)", "Nominal", "HPP", "Keterangan"};
        float[] colRatios = {0.10f, 0.10f, 0.13f, 0.21f, 0.13f, 0.12f, 0.21f};
        boolean[] rightAlign = {false, false, false, false, true, true, false};

        List<SummaryItem> summary = new ArrayList<>();
        summary.add(new SummaryItem("Total Pemasukan", UI.money(totalPemasukan), false));
        summary.add(new SummaryItem("Total Pengeluaran", UI.money(totalPengeluaran), false));
        summary.add(new SummaryItem("Total HPP", UI.money(totalHpp), false));
        summary.add(new SummaryItem("Selisih (Pemasukan - Pengeluaran)",
            UI.money(totalPemasukan - totalPengeluaran), true));

        exportTableDocument(file, landscapeA4, "Laporan Data Transaksi", periode,
            headers, colRatios, rightAlign, rows, summary);
    }

    static void pengeluaran(File file, List<Transaksi> data, String periode) throws IOException {
        double totalPengeluaran = 0;
        List<String[]> rows = new ArrayList<>();
        for (Transaksi t : data) {
            totalPengeluaran += t.getNominal();
            rows.add(new String[]{
                t.getTanggal().toString(),
                t.getKategori(),
                UI.money(t.getNominal()),
                t.getKeterangan().isEmpty() ? "-" : t.getKeterangan()
            });
        }

        String[] headers = {"Tanggal", "Kategori", "Nominal", "Keterangan"};
        float[] colRatios = {0.17f, 0.23f, 0.22f, 0.38f};
        boolean[] rightAlign = {false, false, true, false};

        List<SummaryItem> summary = new ArrayList<>();
        summary.add(new SummaryItem("Jumlah Transaksi Pengeluaran", rows.size() + " transaksi", false));
        summary.add(new SummaryItem("Total Pengeluaran", UI.money(totalPengeluaran), true));

        exportTableDocument(file, PDRectangle.A4, "Laporan Data Pengeluaran", periode,
            headers, colRatios, rightAlign, rows, summary);
    }

    private static void exportTableDocument(File file, PDRectangle pageSize, String title,
                                            String periode, String[] headers, float[] colRatios,
                                            boolean[] rightAlign, List<String[]> rows,
                                            List<SummaryItem> summary) throws IOException {
        float margin = 38f;
        float rowHeight = 20f;
        float headerHeight = 22f;
        float bottomLimit = 52f;
        float pageWidth = pageSize.getWidth();
        float pageHeight = pageSize.getHeight();
        float usableWidth = pageWidth - 2 * margin;
        float[] colWidths = new float[colRatios.length];
        for (int i = 0; i < colRatios.length; i++) {
            colWidths[i] = usableWidth * colRatios[i];
        }

        try (PDDocument document = new PDDocument()) {
            List<PDPage> pages = new ArrayList<>();
            int rowIndex = 0;
            boolean summaryDrawn = false;

            while (!summaryDrawn) {
                PDPage page = new PDPage(pageSize);
                document.addPage(page);
                pages.add(page);
                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    float y = drawHeader(cs, margin, pageHeight - 38f, usableWidth,
                        title, periode, rows.size() + " baris data");
                    y = drawTableHeader(cs, margin, y, colWidths, headers, headerHeight);

                    if (rows.isEmpty() && rowIndex == 0) {
                        y = drawFullWidthMessage(cs, margin, y, usableWidth, rowHeight,
                            "Tidak ada data pada periode yang dipilih.");
                    }

                    while (rowIndex < rows.size() && y - rowHeight >= bottomLimit) {
                        Color bg = (rowIndex % 2 == 1) ? ROW_ALT : Color.WHITE;
                        y = drawTableRow(cs, margin, y, colWidths, rightAlign,
                            rows.get(rowIndex), rowHeight, bg, PDType1Font.HELVETICA, TEXT_DARK);
                        rowIndex++;
                    }

                    if (rowIndex >= rows.size()) {
                        float summaryHeight = 16f + summary.size() * 20f + 12f;
                        if (y - summaryHeight >= bottomLimit) {
                            drawSummaryBox(cs, margin, y - 10f, usableWidth, summary);
                            summaryDrawn = true;
                        }
                    }
                }
            }

            int totalPages = pages.size();
            for (int p = 0; p < totalPages; p++) {
                try (PDPageContentStream cs = new PDPageContentStream(
                        document, pages.get(p), PDPageContentStream.AppendMode.APPEND, true, true)) {
                    drawFooter(cs, margin, 24f, usableWidth, p + 1, totalPages);
                }
            }

            document.save(file);
        }
    }

    private static float drawHeader(PDPageContentStream cs, float x, float topY, float width,
                                    String title, String periode, String info) throws IOException {
        cs.setNonStrokingColor(BRAND_RED);
        cs.setFont(PDType1Font.HELVETICA_BOLD, 9.5f);
        cs.beginText();
        cs.newLineAtOffset(x, topY);
        cs.showText("WARUNG AJU - SISTEM KEUANGAN UMKM");
        cs.endText();

        cs.setNonStrokingColor(TEXT_DARK);
        cs.setFont(PDType1Font.HELVETICA_BOLD, 16f);
        cs.beginText();
        cs.newLineAtOffset(x, topY - 19f);
        cs.showText(clean(title));
        cs.endText();

        String periodeText = "Periode: " + clean(periode == null || periode.trim().isEmpty()
            ? "Semua Periode" : periode);
        String rightMeta = "Dicetak: " + LocalDate.now() + "  |  " + clean(info);

        cs.setNonStrokingColor(TEXT_MUTED);
        cs.setFont(PDType1Font.HELVETICA, 9.5f);
        cs.beginText();
        cs.newLineAtOffset(x, topY - 35f);
        cs.showText(periodeText);
        cs.endText();

        float metaWidth = textWidth(PDType1Font.HELVETICA, 9.5f, rightMeta);
        cs.beginText();
        cs.newLineAtOffset(x + width - metaWidth, topY - 35f);
        cs.showText(rightMeta);
        cs.endText();

        float lineY = topY - 43f;
        cs.setStrokingColor(BRAND_RED);
        cs.setLineWidth(1.4f);
        cs.moveTo(x, lineY);
        cs.lineTo(x + width, lineY);
        cs.stroke();

        return lineY - 12f;
    }

    private static float drawTableHeader(PDPageContentStream cs, float x, float topY,
                                         float[] colWidths, String[] headers, float height)
            throws IOException {
        float totalW = sum(colWidths);
        cs.setNonStrokingColor(BRAND_RED);
        cs.addRect(x, topY - height, totalW, height);
        cs.fill();

        float curX = x;
        cs.setNonStrokingColor(HEADER_TEXT);
        cs.setFont(PDType1Font.HELVETICA_BOLD, 9f);
        for (int i = 0; i < headers.length; i++) {
            String txt = fitText(PDType1Font.HELVETICA_BOLD, 9f, clean(headers[i]), colWidths[i] - 10f);
            cs.beginText();
            cs.newLineAtOffset(curX + 5f, topY - height + 7f);
            cs.showText(txt);
            cs.endText();
            curX += colWidths[i];
        }
        return topY - height;
    }

    private static float drawTableRow(PDPageContentStream cs, float x, float topY,
                                      float[] colWidths, boolean[] rightAlign,
                                      String[] values, float height, Color bg,
                                      PDFont font, Color textColor) throws IOException {
        float totalW = sum(colWidths);
        cs.setNonStrokingColor(bg);
        cs.addRect(x, topY - height, totalW, height);
        cs.fill();

        cs.setStrokingColor(BORDER_COLOR);
        cs.setLineWidth(0.5f);
        cs.addRect(x, topY - height, totalW, height);
        cs.stroke();

        float curX = x;
        float fontSize = 8.5f;
        cs.setNonStrokingColor(textColor);
        cs.setFont(font, fontSize);
        for (int i = 0; i < colWidths.length; i++) {
            String raw = i < values.length && values[i] != null ? values[i] : "";
            String txt = fitText(font, fontSize, clean(raw), colWidths[i] - 10f);
            float tx = curX + 5f;
            if (rightAlign != null && i < rightAlign.length && rightAlign[i]) {
                tx = curX + colWidths[i] - 5f - textWidth(font, fontSize, txt);
            }
            cs.beginText();
            cs.newLineAtOffset(tx, topY - height + 6.5f);
            cs.showText(txt);
            cs.endText();
            curX += colWidths[i];
        }
        return topY - height;
    }

    private static float drawFullWidthMessage(PDPageContentStream cs, float x, float topY,
                                              float width, float height, String message)
            throws IOException {
        cs.setNonStrokingColor(ROW_ALT);
        cs.addRect(x, topY - height, width, height);
        cs.fill();
        cs.setStrokingColor(BORDER_COLOR);
        cs.setLineWidth(0.5f);
        cs.addRect(x, topY - height, width, height);
        cs.stroke();

        cs.setNonStrokingColor(TEXT_MUTED);
        cs.setFont(PDType1Font.HELVETICA, 9f);
        cs.beginText();
        cs.newLineAtOffset(x + 8f, topY - height + 6.5f);
        cs.showText(clean(message));
        cs.endText();
        return topY - height;
    }

    private static void drawSummaryBox(PDPageContentStream cs, float x, float topY,
                                       float width, List<SummaryItem> items) throws IOException {
        float boxHeight = 14f + items.size() * 20f;
        cs.setNonStrokingColor(SUMMARY_BG);
        cs.addRect(x, topY - boxHeight, width, boxHeight);
        cs.fill();
        cs.setStrokingColor(BRAND_RED);
        cs.setLineWidth(0.9f);
        cs.addRect(x, topY - boxHeight, width, boxHeight);
        cs.stroke();

        float y = topY - 18f;
        for (SummaryItem item : items) {
            PDFont font = item.highlight ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA;
            float size = item.highlight ? 10.5f : 9.5f;
            cs.setFont(font, size);
            cs.setNonStrokingColor(item.highlight ? BRAND_RED : TEXT_DARK);
            cs.beginText();
            cs.newLineAtOffset(x + 12f, y);
            cs.showText(clean(item.label));
            cs.endText();

            String val = clean(item.value);
            float vw = textWidth(font, size, val);
            cs.beginText();
            cs.newLineAtOffset(x + width - 12f - vw, y);
            cs.showText(val);
            cs.endText();
            y -= 20f;
        }
    }

    private static void drawFooter(PDPageContentStream cs, float x, float y, float width,
                                   int pageNum, int totalPages) throws IOException {
        cs.setStrokingColor(BORDER_COLOR);
        cs.setLineWidth(0.5f);
        cs.moveTo(x, y + 12f);
        cs.lineTo(x + width, y + 12f);
        cs.stroke();

        cs.setNonStrokingColor(TEXT_MUTED);
        cs.setFont(PDType1Font.HELVETICA, 8.5f);
        cs.beginText();
        cs.newLineAtOffset(x, y);
        cs.showText("Warung Aju - Laporan Keuangan UMKM");
        cs.endText();

        String pageLabel = "Halaman " + pageNum + " dari " + totalPages;
        float pw = textWidth(PDType1Font.HELVETICA, 8.5f, pageLabel);
        cs.beginText();
        cs.newLineAtOffset(x + width - pw, y);
        cs.showText(pageLabel);
        cs.endText();
    }

    private static float textWidth(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(text) / 1000f * fontSize;
    }

    private static String fitText(PDFont font, float fontSize, String text, float maxWidth)
            throws IOException {
        if (text == null) return "";
        if (textWidth(font, fontSize, text) <= maxWidth) return text;
        String ellipsis = "...";
        String candidate = text;
        while (candidate.length() > 1
                && textWidth(font, fontSize, candidate + ellipsis) > maxWidth) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        return candidate + ellipsis;
    }

    private static float sum(float[] arr) {
        float total = 0;
        for (float v : arr) total += v;
        return total;
    }

    private static String clean(String value) {
        return value == null ? "" : value.replaceAll("[^\\x20-\\x7E]", " ");
    }

    private static final class SummaryItem {
        final String label;
        final String value;
        final boolean highlight;

        SummaryItem(String label, String value, boolean highlight) {
            this.label = label;
            this.value = value;
            this.highlight = highlight;
        }
    }
}
