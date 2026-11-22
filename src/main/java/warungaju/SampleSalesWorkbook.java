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
        new Product("Beras Raja Platinum - 5 kg", 68000, 75000),
        new Product("Bimoli Minyak Goreng - 1 L", 15500, 18000),
        new Product("Gulaku Gula Pasir - 1 kg", 14500, 17000),
        new Product("Segitiga Biru Tepung Terigu - 1 kg", 10500, 12500),
        new Product("Indomie Mi Goreng - karton 40 x 85 g", 94000, 110000),
        new Product("Aqua Air Mineral - dus 24 x 600 ml", 39000, 48000),
        new Product("SariWangi Teh Celup - 25 kantong", 7500, 10000),
        new Product("Kapal Api Kopi Sachet - pak 10 x 25 g", 12000, 15000),
        new Product("Sunlight Sabun Cuci Piring - 755 ml", 8500, 11000),
        new Product("Rinso Deterjen - 800 g", 17500, 22000),
        new Product("Paseo Tisu Gulung - pak 10 roll", 11500, 14500),
        new Product("Khong Guan Biskuit Kaleng - 1600 g", 29000, 36000),
        new Product("Ultra Milk Susu UHT - 1 L", 16500, 21000),
        new Product("Telur Ayam Negeri - rak 30 butir", 46000, 54000),
        new Product("Bango Kecap Manis - 600 ml", 12500, 16000)
    };
    private static final String[][] CATALOG = {
        {"Indomie Mi Instan", "Indomie"}, {"Mie Sedaap Mi Instan", "Mie Sedaap"}, {"Pop Mie", "Indomie"}, {"Sarimi Mi Instan", "Sarimi"}, {"Supermi Mi Instan", "Supermi"},
        {"Aqua Air Mineral", "Aqua"}, {"Le Minerale Air Mineral", "Le Minerale"}, {"Cleo Air Mineral", "Cleo"}, {"Teh Botol Sosro", "Sosro"}, {"Pucuk Harum Teh", "Mayora"},
        {"Coca-Cola Minuman Bersoda", "Coca-Cola"}, {"Fanta Minuman Bersoda", "Fanta"}, {"Sprite Minuman Bersoda", "Sprite"}, {"Good Day Kopi", "Kapal Api"}, {"Kopiko 78C Kopi", "Mayora"},
        {"Rinso Deterjen", "Rinso"}, {"So Klin Deterjen", "Wings"}, {"Sunlight Sabun Cuci", "Unilever"}, {"Mama Lemon Sabun Cuci", "Wings"}, {"Lifebuoy Sabun Mandi", "Unilever"},
        {"Lux Sabun Mandi", "Unilever"}, {"Pepsodent Pasta Gigi", "Unilever"}, {"Closeup Pasta Gigi", "Unilever"}, {"Sunsilk Sampo", "Unilever"}, {"Pantene Sampo", "P&G"},
        {"Royco Bumbu", "Unilever"}, {"Masako Kaldu", "Ajinomoto"}, {"Sasa Tepung Bumbu", "Sasa"}, {"Bango Kecap Manis", "Unilever"}, {"ABC Kecap Manis", "Heinz ABC"},
        {"Gulaku Gula Pasir", "Gulaku"}, {"Rose Brand Gula Pasir", "Rose Brand"}, {"Segitiga Biru Tepung", "Bogasari"}, {"Kunci Biru Tepung", "Bogasari"}, {"Bimoli Minyak Goreng", "Bimoli"},
        {"Tropical Minyak Goreng", "Tropical"}, {"Sania Minyak Goreng", "Sania"}, {"Roma Malkist", "Mayora"}, {"Beng-Beng Wafer", "Mayora"}, {"Chitato Keripik", "Indofood"},
        {"Qtela Keripik", "Indofood"}, {"SilverQueen Cokelat", "Delfi"}, {"Oreo Biskuit", "Mondelez"}, {"Tango Wafer", "Orang Tua"}, {"Ultra Milk Susu UHT", "UltraJaya"},
        {"Indomilk Susu UHT", "Indomilk"}, {"Bear Brand Susu Steril", "Nestle"}, {"SariWangi Teh", "Unilever"}, {"Kapal Api Kopi", "Kapal Api"}, {"Paseo Tisu", "Asia Pulp"}
    };
    private static final String[] SIZES = {"40 g", "65 g", "85 g", "100 g", "200 g", "250 g", "330 ml", "500 ml", "750 ml", "1 L"};
    private static final String[] HEADERS = {"Tanggal Transaksi", "Nama Produk", "Jumlah Terjual",
        "Harga Jual/Unit", "Total Penjualan", "HPP/Unit", "Total HPP", "Keterangan"};

    private SampleSalesWorkbook() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 2 && "products".equalsIgnoreCase(args[0])) {
            createProducts(new File(args[1]));
            return;
        }
        String folder = args.length == 0 ? "." : args[0];
        create(new File(folder, "Contoh-Data-Penjualan-500-Baris.xlsx"));
        createProducts(new File(folder, "Contoh-Data-Produk-HPP-500-Baris.xlsx"));
        createExpenses(new File(folder, "Contoh-Data-Pengeluaran-500-Baris.xlsx"));
    }

    static void createProducts(File output) throws IOException {
        try (Workbook book = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(output)) {
            Sheet sheet = book.createSheet("Produk dan HPP");
            String[] headers = {"Nama Produk", "Total Biaya Produksi", "Jumlah Diproduksi", "Harga Jual/Unit", "Stok Awal", "Merek", "Ukuran"};
            CellStyle header = headerStyle(book); Row first = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) { Cell cell = first.createCell(c); cell.setCellValue(headers[c]); cell.setCellStyle(header); }
            for (int i = 0; i < 500; i++) {
                Product contoh = i < PRODUCTS.length ? PRODUCTS[i] : null;
                int cost = contoh == null ? 3000 + (i % 25) * 1200 : (int) contoh.cost;
                int made = contoh == null ? 20 + (i % 40) : 1;
                int price = contoh == null ? (int) Math.ceil((cost / (double) made) * 1.35 / 500D) * 500 : (int) contoh.price;
                int catalogIndex = Math.max(0, i - PRODUCTS.length);
                String[] catalog = CATALOG[catalogIndex % CATALOG.length]; String size = SIZES[(catalogIndex / CATALOG.length) % SIZES.length];
                String name = contoh == null ? catalog[0] + " - " + size : contoh.name;
                Row row = sheet.createRow(i + 1); row.createCell(0).setCellValue(name);
                row.createCell(1).setCellValue(cost); row.createCell(2).setCellValue(made); row.createCell(3).setCellValue(Math.max(price, 1000)); row.createCell(4).setCellValue(contoh == null ? 80 + (i % 70) : 1000);
                row.createCell(5).setCellValue(contoh == null ? catalog[1] : "Sesuai nama produk"); row.createCell(6).setCellValue(contoh == null ? size : "Sesuai nama produk");
            }
            sheet.createFreezePane(0, 1); for (int c = 0; c < headers.length; c++) sheet.autoSizeColumn(c); book.write(out);
        }
    }

    static void createExpenses(File output) throws IOException {
        String[] categories = {"Bahan baku", "Operasional", "Transportasi", "Listrik dan air", "Sewa", "Kemasan", "Gaji harian", "Perlengkapan toko"};
        try (Workbook book = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(output)) {
            Sheet sheet = book.createSheet("Pengeluaran"); String[] headers = {"Tanggal Transaksi", "Kategori", "Nominal", "Keterangan"};
            CellStyle header = headerStyle(book); Row first = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) { Cell cell = first.createCell(c); cell.setCellValue(headers[c]); cell.setCellStyle(header); }
            LocalDate start = LocalDate.of(2026, 1, 1);
            for (int i = 0; i < 500; i++) { Row row = sheet.createRow(i + 1); row.createCell(0).setCellValue(start.plusDays(i / 2).toString()); row.createCell(1).setCellValue(categories[i % categories.length]); row.createCell(2).setCellValue(25000 + (i % 20) * 17500); row.createCell(3).setCellValue("Biaya usaha periode " + (i + 1)); }
            sheet.createFreezePane(0, 1); for (int c = 0; c < headers.length; c++) sheet.autoSizeColumn(c); book.write(out);
        }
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
