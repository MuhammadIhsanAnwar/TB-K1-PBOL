package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ExcelServiceTest {
    private static final String[] SALES_HEADERS = {
        "Tanggal Transaksi", "Nama Produk", "Jumlah Terjual", "Harga Jual/Unit",
        "Total Penjualan", "HPP/Unit", "Total HPP", "Keterangan"
    };
    private static final String[] PRODUCT_HEADERS = {
        "Nama Produk", "HPP", "Harga Jual/Unit", "Stok Awal"
    };

    @Test
    void templateHasHeadersAndNoExampleSaleThatCouldBeImported() throws Exception {
        File file = File.createTempFile("warungaju-template", ".xlsx");
        try {
            new ExcelService().buatTemplate(file);
            try (Workbook book = new XSSFWorkbook(file)) {
                assertEquals("Penjualan", book.getSheetAt(0).getSheetName());
                assertEquals("Tanggal Transaksi", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
                assertHeaders(book.getSheetAt(0), SALES_HEADERS);
                assertEquals(2, book.getNumberOfSheets());
                assertTrue(book.getSheet("Petunjuk") != null);
            }
        } finally {
            file.delete();
        }
    }

    @Test
    void importsExcelDateAndStoresQuantityAndTotalHpp() throws Exception {
        File file = File.createTempFile("warungaju-sales", ".xlsx");
        try {
            try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                Sheet sheet = book.createSheet("Penjualan");
                writeHeader(sheet, SALES_HEADERS);
                Row row = sheet.createRow(1);
                Cell date = row.createCell(0); date.setCellValue(java.sql.Date.valueOf(LocalDate.of(2026, 11, 22)));
                row.createCell(1).setCellValue("Kopi"); row.createCell(2).setCellValue(3);
                row.createCell(3).setCellValue(12000); row.createCell(5).setCellValue(5000);
                book.write(out);
            }
            Transaksi sale = new ExcelService().impor(file, new HashSet<String>(Arrays.asList("Kopi"))).get(0);
            assertEquals(3, sale.getJumlahProduk());
            assertEquals(36000, sale.getNominal(), 0.001);
            assertEquals(15000, sale.getHpp(), 0.001);
        } finally {
            file.delete();
        }
    }

    @Test
    void rejectsFractionalSalesQuantity() throws Exception {
        File file = File.createTempFile("warungaju-invalid-sales", ".xlsx");
        try {
            try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                Sheet sheet = book.createSheet("Penjualan");
                writeHeader(sheet, SALES_HEADERS);
                Row row = sheet.createRow(1);
                row.createCell(0).setCellValue("2026-11-22"); row.createCell(1).setCellValue("Kopi");
                row.createCell(2).setCellValue(1.5); row.createCell(3).setCellValue(12000); row.createCell(5).setCellValue(5000);
                book.write(out);
            }
            assertThrows(java.io.IOException.class,
                () -> new ExcelService().impor(file, Collections.singleton("Kopi")));
        } finally {
            file.delete();
        }
    }

    @Test
    void expenseTemplateHasExpectedHeaders() throws Exception {
        File file = File.createTempFile("warungaju-expense-template", ".xlsx");
        try {
            new ExcelService().buatTemplatePengeluaran(file);
            try (Workbook book = new XSSFWorkbook(file)) {
                assertEquals("Pengeluaran", book.getSheetAt(0).getSheetName());
                assertEquals("Tanggal Transaksi", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
                assertEquals("Kategori", book.getSheetAt(0).getRow(0).getCell(1).getStringCellValue());
                assertEquals("Nominal", book.getSheetAt(0).getRow(0).getCell(2).getStringCellValue());
                assertHeaders(book.getSheetAt(0),
                    "Tanggal Transaksi", "Kategori", "Nominal", "Keterangan");
                assertTrue(book.getSheet("Petunjuk") != null);
            }
        } finally {
            file.delete();
        }
    }

    @Test
    void importsExpenseWithExcelDate() throws Exception {
        File file = File.createTempFile("warungaju-expense", ".xlsx");
        try {
            try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                Sheet sheet = book.createSheet("Pengeluaran");
                writeHeader(sheet, "Tanggal Transaksi", "Kategori", "Nominal", "Keterangan");
                Row row = sheet.createRow(1);
                row.createCell(0).setCellValue(java.sql.Date.valueOf(LocalDate.of(2026, 11, 22)));
                row.createCell(1).setCellValue("Listrik");
                row.createCell(2).setCellValue(275000);
                row.createCell(3).setCellValue("November");
                book.write(out);
            }
            Transaksi expense = new ExcelService().imporPengeluaran(file).get(0);
            assertEquals(LocalDate.of(2026, 11, 22), expense.getTanggal());
            assertEquals(Transaksi.PENGELUARAN, expense.getJenis());
            assertEquals("Listrik", expense.getKategori());
            assertEquals(275000, expense.getNominal(), 0.001);
            assertEquals("November", expense.getKeterangan());
        } finally {
            file.delete();
        }
    }

    @Test
    void rejectsExpenseWithNonPositiveAmount() throws Exception {
        File file = File.createTempFile("warungaju-invalid-expense", ".xlsx");
        try {
            try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                Sheet sheet = book.createSheet("Pengeluaran");
                writeHeader(sheet, "Tanggal Transaksi", "Kategori", "Nominal", "Keterangan");
                Row row = sheet.createRow(1);
                row.createCell(0).setCellValue("2026-11-22");
                row.createCell(1).setCellValue("Listrik");
                row.createCell(2).setCellValue(0);
                book.write(out);
            }
            assertThrows(java.io.IOException.class, () -> new ExcelService().imporPengeluaran(file));
        } finally {
            file.delete();
        }
    }

    @Test
    void productTemplateUsesHppAsTheOnlyUnitCostColumn() throws Exception {
        File file = File.createTempFile("warungaju-product-template", ".xlsx");
        try {
            new ExcelService().buatTemplateProduk(file);
            try (Workbook book = new XSSFWorkbook(file)) {
                assertHeaders(book.getSheetAt(0), PRODUCT_HEADERS);
            }
        } finally {
            file.delete();
        }
    }

    @Test
    void generatedProductExampleCanBeImportedUsingHppColumn() throws Exception {
        File file = File.createTempFile("warungaju-example-products", ".xlsx");
        try {
            SampleSalesWorkbook.createProducts(file);

            java.util.List<Produk> products = new ExcelService().imporProduk(file);

            assertEquals(500, products.size());
            assertEquals("Beras Raja Platinum - 5 kg", products.get(0).getNama());
            assertEquals(68000, products.get(0).getHpp(), 0.001);
        } finally {
            file.delete();
        }
    }

    @Test
    void rejectsProductHeadersThatAreRenamedReorderedOrExtended() throws Exception {
        String[][] invalidHeaders = {
            {"Nama Produk", "Biaya Produksi per Unit", "Harga Jual/Unit", "Stok Awal"},
            {"Nama Produk", "Harga Jual/Unit", "HPP", "Stok Awal"},
            {"Nama Produk", "HPP", "Harga Jual/Unit", "Stok Awal", "Biaya per Unit"}
        };
        for (String[] headers : invalidHeaders) {
            File file = File.createTempFile("warungaju-invalid-product-header", ".xlsx");
            try {
                try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                    writeHeader(book.createSheet("Produk dan HPP"), headers);
                    book.write(out);
                }
                assertThrows(java.io.IOException.class, () -> new ExcelService().imporProduk(file));
            } finally {
                file.delete();
            }
        }
    }

    @Test
    void rejectsHeadersWithAddedWhitespaceOrMissingColumns() throws Exception {
        String[][] invalidHeaders = {
            {"Tanggal Transaksi ", "Nama Produk", "Jumlah Terjual", "Harga Jual/Unit",
                "Total Penjualan", "HPP/Unit", "Total HPP", "Keterangan"},
            {"Tanggal Transaksi", "Nama Produk", "Jumlah Terjual", "Harga Jual/Unit",
                "Total Penjualan", "HPP/Unit", "Total HPP"}
        };
        for (String[] headers : invalidHeaders) {
            File file = File.createTempFile("warungaju-invalid-sales-header", ".xlsx");
            try {
                try (Workbook book = new XSSFWorkbook(); java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                    writeHeader(book.createSheet("Penjualan"), headers);
                    book.write(out);
                }
                assertThrows(java.io.IOException.class,
                    () -> new ExcelService().impor(file, Collections.<String>emptySet()));
            } finally {
                file.delete();
            }
        }
    }

    private void writeHeader(Sheet sheet, String... headers) {
        Row row = sheet.createRow(0);
        for (int column = 0; column < headers.length; column++) {
            row.createCell(column).setCellValue(headers[column]);
        }
    }

    private void assertHeaders(Sheet sheet, String... expected) {
        Row row = sheet.getRow(0);
        assertEquals(expected.length, row.getLastCellNum());
        for (int column = 0; column < expected.length; column++) {
            assertEquals(expected[column], row.getCell(column).getStringCellValue());
        }
    }
}
