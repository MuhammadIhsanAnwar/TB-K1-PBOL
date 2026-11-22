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
    @Test
    void templateHasHeadersAndNoExampleSaleThatCouldBeImported() throws Exception {
        File file = File.createTempFile("warungaju-template", ".xlsx");
        try {
            new ExcelService().buatTemplate(file);
            try (Workbook book = new XSSFWorkbook(file)) {
                assertEquals("Penjualan", book.getSheetAt(0).getSheetName());
                assertEquals("Tanggal Transaksi", book.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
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
                Row row = book.createSheet("Penjualan").createRow(1);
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
                Row row = book.createSheet("Pengeluaran").createRow(1);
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
                Row row = book.createSheet("Pengeluaran").createRow(1);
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
}
