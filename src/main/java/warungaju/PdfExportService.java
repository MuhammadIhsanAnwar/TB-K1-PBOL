package warungaju;

import java.io.File;
import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/** PDF ringkas untuk laporan keuangan; nilainya sama dengan tampilan aplikasi. */
final class PdfExportService {
    private PdfExportService() { }
    static void laporan(File file, List<Laporan> reports) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (Laporan report : reports) {
                PDPage page = new PDPage(); document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText(); content.setFont(PDType1Font.HELVETICA_BOLD, 16); content.newLineAtOffset(54, 780); content.showText(report.judul());
                    content.setFont(PDType1Font.HELVETICA, 11); float y = 740;
                    for (Laporan.Baris line : report.baris()) {
                        content.newLineAtOffset(0, y == 740 ? 0 : -24);
                        content.showText(clean(line.label) + ": " + clean(UI.money(line.nilai))); y -= 24;
                    }
                    content.endText();
                }
            }
            document.save(file);
        }
    }
    private static String clean(String value) { return value.replaceAll("[^\\x20-\\x7E]", " "); }
}
