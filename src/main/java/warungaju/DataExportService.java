package warungaju;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Ekspor generik untuk data yang tampil pada setiap menu. */
final class DataExportService {
    private DataExportService() { }
    static void excel(File file, String title, String[] headers, List<Object[]> rows) throws IOException {
        try (Workbook book = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(file)) {
            Sheet sheet = book.createSheet(title.length() > 31 ? title.substring(0, 31) : title);
            Row header = sheet.createRow(0); for (int c = 0; c < headers.length; c++) header.createCell(c).setCellValue(headers[c]);
            for (int r = 0; r < rows.size(); r++) { Row row = sheet.createRow(r + 1); for (int c = 0; c < rows.get(r).length; c++) row.createCell(c).setCellValue(String.valueOf(rows.get(r)[c])); }
            for (int c = 0; c < headers.length; c++) sheet.autoSizeColumn(c); book.write(out);
        }
    }
    static void pdf(File file, String title, String[] headers, List<Object[]> rows) throws IOException {
        try (PDDocument document = new PDDocument()) {
            int start = 0; do { PDPage page = new PDPage(); document.addPage(page);
                try (PDPageContentStream s = new PDPageContentStream(document, page)) {
                    s.beginText(); s.setFont(PDType1Font.HELVETICA_BOLD, 14); s.newLineAtOffset(35, 790); s.showText(clean(title));
                    s.setFont(PDType1Font.HELVETICA, 8); s.newLineAtOffset(0, -22); s.showText(clean(join(headers)));
                    for (int r = start; r < Math.min(start + 28, rows.size()); r++) { s.newLineAtOffset(0, -18); s.showText(clean(join(rows.get(r)))); } s.endText();
                } start += 28;
            } while (start < rows.size()); document.save(file);
        }
    }
    static String join(Object[] row) { StringBuilder b = new StringBuilder(); for (Object item : row) { if (b.length() > 0) b.append(" | "); b.append(item); } return b.toString(); }
    static String clean(String value) { return value.replaceAll("[^\\x20-\\x7E]", " "); }
}
