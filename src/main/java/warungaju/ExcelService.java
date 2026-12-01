package warungaju;

import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExcelService {
    private static final String[] HEADERS={"Tanggal Transaksi","Nama Produk","Jumlah Terjual","Harga Jual/Unit","Total Penjualan","HPP/Unit","Total HPP","Keterangan"};
    static final String[] PRODUCT_HEADERS={"Nama Produk", "HPP", "Harga Jual/Unit", "Stok Awal"};
    private static final String[] EXPENSE_HEADERS={"Tanggal Transaksi", "Kategori", "Nominal", "Keterangan"};

    public void buatTemplate(File file) throws IOException {
        try (Workbook book = new XSSFWorkbook();
             OutputStream out = new FileOutputStream(file)) {
            Sheet sheet = book.createSheet("Penjualan");
            CellStyle headerStyle = book.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_RED.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = book.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }
            sheet.createFreezePane(0, 1);
            Sheet guide = book.createSheet("Petunjuk");
            guide.createRow(0).createCell(0).setCellValue("Petunjuk impor penjualan");
            guide.createRow(1).createCell(0).setCellValue("Isi sheet Penjualan mulai baris 2. Jangan mengubah nama atau urutan header.");
            guide.createRow(2).createCell(0).setCellValue("Tanggal wajib yyyy-MM-dd; jumlah harus bilangan bulat positif.");
            guide.createRow(3).createCell(0).setCellValue("Produk harus sudah dibuat di menu Produk dan HPP.");
            guide.createRow(4).createCell(0).setCellValue("Kolom Total Penjualan dan Total HPP dihitung aplikasi saat impor.");
            guide.autoSizeColumn(0);
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            book.write(out);
        }
    }

    public List<Transaksi> impor(File file, Set<String> produkTerdaftar) throws IOException {
        List<Transaksi> result = new ArrayList<>();
        try (Workbook book = WorkbookFactory.create(file)) {
            Sheet sheet = book.getSheetAt(0);
            validasiHeader(sheet, HEADERS);
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || row.getCell(0) == null) continue;
                String tanggal = dateCell(row.getCell(0)), nama = cell(row, 1);
                int jumlah = integerCell(row, 2, r + 1);
                double harga = positiveMoney(row, 3, "Harga jual/unit", r + 1);
                double hpp = nonNegativeMoney(row, 5, "HPP/unit", r + 1);
                if (tanggal.isEmpty() || nama.isEmpty()) {
                    throw new IOException("Data tidak valid pada baris " + (r + 1));
                }
                if (!produkTerdaftar.isEmpty() && !produkTerdaftar.contains(nama)) {
                    throw new IOException("Produk '" + nama + "' belum terdaftar pada baris " + (r + 1));
                }
                try {
                    result.add(new Transaksi(LocalDate.parse(tanggal), "Pemasukan", "Penjualan",
                        jumlah * harga, jumlah * hpp, cell(row, 7), nama, jumlah));
                } catch (ValidasiException | java.time.format.DateTimeParseException ex) {
                    throw new IOException("Data tidak valid pada baris " + (r + 1) + ": " + ex.getMessage());
                }
            }
        }
        return result;
    }

    public void buatTemplateProduk(File file) throws IOException {
        try (Workbook book = new XSSFWorkbook(); OutputStream out = new FileOutputStream(file)) {
            Sheet sheet = book.createSheet("Produk dan HPP");
            writeHeader(book, sheet, PRODUCT_HEADERS);
            Sheet guide = book.createSheet("Petunjuk");
            guide.createRow(0).createCell(0).setCellValue("Isi produk mulai baris 2. Kolom HPP diisi biaya produksi per unit. Jangan mengubah nama atau urutan kolom.");
            guide.autoSizeColumn(0); book.write(out);
        }
    }

    public List<Produk> imporProduk(File file) throws IOException {
        List<Produk> result = new ArrayList<>(); Set<String> names = new HashSet<>();
        try (Workbook book = WorkbookFactory.create(file)) {
            Sheet sheet = book.getSheetAt(0);
            validasiHeader(sheet, PRODUCT_HEADERS);
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r); if (row == null || row.getCell(0) == null) continue;
                String name = cell(row, 0);
                double cost = nonNegativeMoney(row, 1, "HPP", r + 1);
                double price = positiveMoney(row, 2, "Harga jual/unit", r + 1);
                int stock = integerCell(row, 3, r + 1);
                if (name.isEmpty() || !names.add(name.toLowerCase(Locale.ROOT)))
                    throw new IOException("Nama produk kosong atau duplikat pada baris " + (r + 1));
                try { result.add(new Produk(name, cost, price, stock)); }
                catch (ValidasiException ex) { throw new IOException("Data produk tidak valid pada baris " + (r + 1) + ": " + ex.getMessage()); }
            }
        }
        return result;
    }

    public void buatTemplatePengeluaran(File file) throws IOException {
        try (Workbook book = new XSSFWorkbook(); OutputStream out = new FileOutputStream(file)) {
            Sheet sheet = book.createSheet("Pengeluaran"); writeHeader(book, sheet, EXPENSE_HEADERS);
            Sheet guide = book.createSheet("Petunjuk");
            guide.createRow(0).createCell(0).setCellValue("Isi pengeluaran mulai baris 2. Tanggal wajib yyyy-MM-dd dan nominal harus lebih dari 0. Jangan mengubah nama atau urutan kolom.");
            guide.autoSizeColumn(0); book.write(out);
        }
    }

    public List<Transaksi> imporPengeluaran(File file) throws IOException {
        List<Transaksi> result = new ArrayList<>();
        try (Workbook book = WorkbookFactory.create(file)) {
            Sheet sheet = book.getSheetAt(0);
            validasiHeader(sheet, EXPENSE_HEADERS);
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r); if (row == null || row.getCell(0) == null) continue;
                String date = dateCell(row.getCell(0)), category = cell(row, 1);
                double amount = positiveMoney(row, 2, "Nominal", r + 1);
                if (date.isEmpty() || category.isEmpty()) throw new IOException("Data pengeluaran tidak valid pada baris " + (r + 1));
                try { result.add(new Transaksi(LocalDate.parse(date), Transaksi.PENGELUARAN, category, amount, cell(row, 3))); }
                catch (RuntimeException ex) { throw new IOException("Data pengeluaran tidak valid pada baris " + (r + 1) + ": " + ex.getMessage()); }
            }
        }
        return result;
    }

    /** Membuat workbook ringkasan yang sama dengan angka di menu Laporan Keuangan. */
    public void eksporLaporan(File file, List<Laporan> laporan) throws IOException {
        try (Workbook book = new XSSFWorkbook(); OutputStream out = new FileOutputStream(file)) {
            CellStyle titleStyle = book.createCellStyle();
            Font titleFont = book.createFont();
            titleFont.setBold(true); titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);
            CellStyle moneyStyle = book.createCellStyle();
            moneyStyle.setDataFormat(book.createDataFormat().getFormat("Rp #,##0.00;[Red]-Rp #,##0.00"));
            for (Laporan item : laporan) {
                String name = item.judul().replace("Laporan ", "");
                if (name.length() > 31) name = name.substring(0, 31);
                Sheet sheet = book.createSheet(name);
                Row title = sheet.createRow(0);
                Cell heading = title.createCell(0); heading.setCellValue(item.judul()); heading.setCellStyle(titleStyle);
                Row header = sheet.createRow(2);
                header.createCell(0).setCellValue("Keterangan");
                header.createCell(1).setCellValue("Nilai (Rp)");
                int rowIndex = 3;
                for (Laporan.Baris line : item.baris()) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(line.label);
                    Cell amount = row.createCell(1); amount.setCellValue(line.nilai); amount.setCellStyle(moneyStyle);
                }
                sheet.autoSizeColumn(0); sheet.autoSizeColumn(1); sheet.createFreezePane(0, 3);
            }
            book.write(out);
        }
    }

    private void validasiHeader(Sheet sheet, String[] expectedHeaders) throws IOException {
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw new IOException("File Excel kosong atau tidak memiliki baris header pada baris 1.");
        }

        int actualCount = Math.max(0, headerRow.getLastCellNum());
        if (actualCount != expectedHeaders.length) {
            throw new IOException(
                "Jumlah kolom tidak sesuai template (ditemukan " + actualCount
                + " kolom, seharusnya " + expectedHeaders.length + " kolom: "
                + String.join(", ", expectedHeaders) + ")."
            );
        }

        for (int i = 0; i < expectedHeaders.length; i++) {
            String actualName = headerCell(headerRow, i);
            if (!actualName.equals(expectedHeaders[i])) {
                throw new IOException(
                    "Nama atau urutan kolom ke-" + (i + 1) + " tidak sesuai. "
                    + "Ditemukan '" + actualName + "', seharusnya '" + expectedHeaders[i] + "'."
                );
            }
        }
    }

    private String headerCell(Row row, int index) {
        Cell cell = row.getCell(index);
        if (cell == null) return "";
        return new DataFormatter(Locale.ROOT).formatCellValue(cell);
    }

    private String cell(Row row, int index) {
        Cell cell = row.getCell(index);
        if (cell == null) return "";
        DataFormatter formatter = new DataFormatter(Locale.ROOT);
        return formatter.formatCellValue(cell).trim();
    }

    private void writeHeader(Workbook book, Sheet sheet, String[] headers) {
        CellStyle style = book.createCellStyle(); style.setFillForegroundColor(IndexedColors.DARK_RED.getIndex()); style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font = book.createFont(); font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex()); style.setFont(font);
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) { Cell cell = row.createCell(i); cell.setCellValue(headers[i]); cell.setCellStyle(style); sheet.autoSizeColumn(i); }
        sheet.createFreezePane(0, 1);
    }

    private String dateCell(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.NUMERIC
                && (DateUtil.isCellDateFormatted(cell) || cell.getNumericCellValue() < 100000D)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        return new DataFormatter(Locale.ROOT).formatCellValue(cell).trim();
    }

    private int integerCell(Row row, int column, int displayRow) throws IOException {
        double value = number(row, column, "Jumlah terjual", displayRow);
        if (value <= 0 || value != Math.rint(value)) {
            throw new IOException("Jumlah terjual pada baris " + displayRow + " harus bilangan bulat positif.");
        }
        return (int) value;
    }

    private double positiveMoney(Row row, int column, String label, int displayRow) throws IOException {
        double value = number(row, column, label, displayRow);
        if (value <= 0) throw new IOException(label + " pada baris " + displayRow + " harus lebih dari 0.");
        return value;
    }

    private double nonNegativeMoney(Row row, int column, String label, int displayRow) throws IOException {
        double value = number(row, column, label, displayRow);
        if (value < 0) throw new IOException(label + " pada baris " + displayRow + " tidak boleh negatif.");
        return value;
    }

    private double number(Row row, int column, String label, int displayRow) throws IOException {
        Cell raw = row.getCell(column);
        if (raw != null && raw.getCellType() == CellType.NUMERIC) {
            return raw.getNumericCellValue();
        }
        String text = cell(row, column).replace("Rp", "").replace("rp", "").replace(" ", "")
            .replace(".", "").replace(",", ".");
        try { return Double.parseDouble(text); }
        catch (NumberFormatException ex) { throw new IOException(label + " pada baris " + displayRow + " harus berupa angka."); }
    }
}