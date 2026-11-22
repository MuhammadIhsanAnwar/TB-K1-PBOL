package warungaju;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Generator data contoh penjualan grosir/eceran yang siap diimpor ke aplikasi. */
public final class SampleSalesWorkbook {
    private static final Product[] PRODUCTS = {
        new Product("Beras Premium 5 kg", 68000, 75000),
        new Product("Minyak Goreng 1 L", 15500, 18000),
        new Product("Gula Pasir 1 kg", 14500, 17000),
        new Product("Tepung Terigu 1 kg", 10500, 12500),
        new Product("Mie Instan Karton", 94000, 110000),
        new Product("Air Mineral Dus", 39000, 48000),
        new Product("Teh Celup Kotak", 7500, 10000),
        new Product("Kopi Sachet Pak", 12000, 15000),
        new Product("Sabun Cuci Piring", 8500, 11000),
        new Product("Deterjen 800 g", 17500, 22000),
        new Product("Tisu Gulung Pak", 11500, 14500),
        new Product("Biskuit Kaleng", 29000, 36000),
        new Product("Susu UHT 1 L", 16500, 21000),
        new Product("Telur Ayam Rak", 46000, 54000),
        new Product("Kecap Manis 600 ml", 12500, 16000)
    };
    private static final String[] HEADERS = {"Tanggal Transaksi", "Nama Produk", "Jumlah Terjual",
        "Harga Jual/Unit", "Total Penjualan", "HPP/Unit", "Total HPP", "Keterangan"};

    private SampleSalesWorkbook() {
    }

    public static void main(String[] args) throws IOException {
        File output = new File(args.length == 0 ? "Contoh-Data-Penjualan-500-Baris.xlsx" : args[0]);
        create(output);
    }

    static void create(File output) throws IOException {
        try (Workbook book = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(output)) {
            CellStyle header = headerStyle(book);
            CellStyle currency = book.createCellStyle();
            currency.setDataFormat(book.createDataFormat().getFormat("Rp #,##0"));
            Sheet sales = book.createSheet("Penjualan");
            Row heading = sales.createRow(0);
            for (int column = 0; column < HEADERS.length; column++) {
                Cell cell = heading.createCell(column);
                cell.setCellValue(HEADERS[column]);
                cell.setCellStyle(header);
            }
            sales.createFreezePane(0, 1);

            Map<String, Integer> minimumStock = new LinkedHashMap<>();
            LocalDate start = LocalDate.of(2026, 1, 2);
            for (int index = 0; index < 500; index++) {
                Product product = PRODUCTS[(index * 7 + index / 13) % PRODUCTS.length];
                int quantity = 1 + ((index * 5 + index / 9) % 12);
                LocalDate date = start.plusDays(index / 2);
                Row row = sales.createRow(index + 1);
                row.createCell(0).setCellValue(date.toString());
                row.createCell(1).setCellValue(product.name);
                row.createCell(2).setCellValue(quantity);
                Cell price = row.createCell(3); price.setCellValue(product.price); price.setCellStyle(currency);
                Cell totalSales = row.createCell(4); totalSales.setCellFormula("C" + (index + 2) + "*D" + (index + 2)); totalSales.setCellStyle(currency);
                Cell cost = row.createCell(5); cost.setCellValue(product.cost); cost.setCellStyle(currency);
                Cell totalCost = row.createCell(6); totalCost.setCellFormula("C" + (index + 2) + "*F" + (index + 2)); totalCost.setCellStyle(currency);
                row.createCell(7).setCellValue(quantity >= 8 ? "Penjualan grosir" : "Penjualan eceran");
                Integer old = minimumStock.get(product.name);
                minimumStock.put(product.name, (old == null ? 0 : old) + quantity);
            }
            for (int column = 0; column < HEADERS.length; column++) sales.autoSizeColumn(column);

            Sheet products = book.createSheet("Daftar Produk");
            Row productHeader = products.createRow(0);
            String[] productColumns = {"Nama Produk", "HPP/Unit", "Harga Jual/Unit", "Stok Minimum untuk Impor"};
            for (int column = 0; column < productColumns.length; column++) {
                Cell cell = productHeader.createCell(column);
                cell.setCellValue(productColumns[column]); cell.setCellStyle(header);
            }
            for (int index = 0; index < PRODUCTS.length; index++) {
                Product product = PRODUCTS[index];
                Row row = products.createRow(index + 1);
                row.createCell(0).setCellValue(product.name);
                Cell cost = row.createCell(1); cost.setCellValue(product.cost); cost.setCellStyle(currency);
                Cell price = row.createCell(2); price.setCellValue(product.price); price.setCellStyle(currency);
                row.createCell(3).setCellValue(minimumStock.get(product.name));
            }
            for (int column = 0; column < productColumns.length; column++) products.autoSizeColumn(column);

            Sheet guide = book.createSheet("Petunjuk");
            guide.createRow(0).createCell(0).setCellValue("Data contoh penjualan UMKM perdagangan grosir/eceran");
            guide.createRow(1).createCell(0).setCellValue("Terdapat 500 transaksi pada hari yang bervariasi sepanjang 2026.");
            guide.createRow(2).createCell(0).setCellValue("Buat dahulu semua produk pada sheet Daftar Produk di menu Produk dan HPP.");
            guide.createRow(3).createCell(0).setCellValue("Isi stok produk minimal sesuai kolom Stok Minimum untuk Impor sebelum mengimpor.");
            guide.createRow(4).createCell(0).setCellValue("Impor hanya sheet Penjualan; kolom total akan dihitung kembali oleh aplikasi.");
            guide.autoSizeColumn(0);
            book.write(out);
        }
    }

    private static CellStyle headerStyle(Workbook book) {
        CellStyle style = book.createCellStyle();
        style.setFillForegroundColor(IndexedColors.DARK_RED.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        Font font = book.createFont();
        font.setBold(true); font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        return style;
    }

    private static final class Product {
        final String name;
        final double cost;
        final double price;

        Product(String name, double cost, double price) {
            this.name = name;
            this.cost = cost;
            this.price = price;
        }
    }
}
