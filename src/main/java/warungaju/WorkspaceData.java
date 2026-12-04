package warungaju;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WorkspaceData {
    public List<TransactionData> transactions = new ArrayList<>();
    public List<ProductData> products = new ArrayList<>();
    public List<MonthlyCapitalData> monthlyCapitals = new ArrayList<>();
    public SimulationSettings simulation = new SimulationSettings();
    public CashFlowSettings cashFlow = new CashFlowSettings();
    public boolean actualDataImported;

    public void normalize() {
        if (transactions == null) transactions = new ArrayList<>();
        if (products == null) products = new ArrayList<>();
        if (monthlyCapitals == null) monthlyCapitals = new ArrayList<>();
        if (simulation == null) simulation = new SimulationSettings();
        if (cashFlow == null) cashFlow = new CashFlowSettings();
        if (cashFlow.forecastMonths > 0 && cashFlow.forecastResult == 0) {
            cashFlow.forecastResult = new PrediksiArusKas(
                cashFlow.startingBalance,
                cashFlow.monthlyIncome,
                cashFlow.monthlyExpenses,
                cashFlow.forecastMonths
            ).hitung();
        }
    }

    public List<Transaksi> toTransactions() {
        Map<String, String> productIdsByName = new HashMap<>();
        for (Produk p : toProducts()) {
            productIdsByName.put(p.getNama().toLowerCase(Locale.ROOT), p.getId());
        }
        List<Transaksi> result = new ArrayList<>();
        for (TransactionData item : transactions) {
            if (item != null && item.date != null) {
                try {
                    String prodId = item.productId;
                    if ((prodId == null || prodId.trim().isEmpty())
                            && item.product != null && !item.product.trim().isEmpty()) {
                        prodId = productIdsByName.get(item.product.trim().toLowerCase(Locale.ROOT));
                    }
                    result.add(new Transaksi(item.id, LocalDate.parse(item.date), item.type,
                        item.categoryId, item.category, item.amount, item.hpp, item.description,
                        prodId, item.product, item.quantity));
                } catch (ValidasiException | java.time.format.DateTimeParseException ex) {
                    // Baris rusak dari cloud dilewati supaya satu data lama tidak
                    // menggagalkan seluruh workspace. Data tetap utuh di Supabase.
                    System.err.println("Transaksi dilewati (" + item.date + "): " + ex.getMessage());
                }
            }
        }
        return result;
    }

    public List<Produk> toProducts() {
        List<Produk> result = new ArrayList<>();
        for (ProductData item : products) {
            if (item == null) {
                continue;
            }
            try {
                result.add(new Produk(item.id, item.name, item.productionCost,
                    item.sellingPrice, item.stock));
            } catch (ValidasiException ex) {
                // Data lama yang tidak valid tidak boleh menggagalkan seluruh workspace.
                System.err.println("Produk dilewati (" + item.name + "): " + ex.getMessage());
            }
        }
        return result;
    }

    public List<ModalBulanan> toMonthlyCapitals() {
        List<ModalBulanan> result = new ArrayList<>();
        for (MonthlyCapitalData item : monthlyCapitals) {
            if (item == null) {
                continue;
            }
            try {
                result.add(new ModalBulanan(item.id, item.year, item.month,
                    item.amount, item.description));
            } catch (ValidasiException ex) {
                System.err.println("Modal bulanan dilewati (" + item.year + "-"
                    + item.month + "): " + ex.getMessage());
            }
        }
        return result;
    }

    public static class TransactionData {
        public String id;
        public String date;
        public String type;
        public String categoryId;
        public String category;
        public double amount;
        public double hpp;
        public String description;
        public String productId;
        public String product;
        /** 0 dipakai untuk transaksi lama/non-penjualan. */
        public int quantity;

        public TransactionData() {
        }

        public TransactionData(Transaksi transaksi) {
            id = transaksi.getId();
            date = transaksi.getTanggal().toString();
            type = transaksi.getJenis();
            categoryId = transaksi.getKategoriId();
            category = transaksi.getKategori();
            amount = transaksi.getNominal();
            hpp = transaksi.getHpp();
            description = transaksi.getKeterangan();
            productId = transaksi.getProdukId();
            product = transaksi.getProduk();
            quantity = transaksi.getJumlahProduk();
        }
    }

    public static class ProductData {
        public String id;
        public String name;
        public double productionCost;
        public double sellingPrice;
        public int stock;

        public ProductData() {
        }

        public ProductData(Produk produk) {
            id = produk.getId();
            name = produk.getNama();
            productionCost = produk.getBiayaProduksi();
            sellingPrice = produk.getHargaJual();
            stock = produk.getStok();
        }
    }

    public static class MonthlyCapitalData {
        public String id;
        public int year;
        public int month;
        public double amount;
        public String description;

        public MonthlyCapitalData() {
        }

        public MonthlyCapitalData(ModalBulanan modal) {
            id = modal.getId();
            year = modal.getTahun();
            month = modal.getBulan();
            amount = modal.getNominal();
            description = modal.getKeterangan();
        }
    }

    public static class SimulationSettings {
        public double ingredientPrice = 9000;
        public int employeeCount = 2;
        public double salaryPerEmployee = 2500000;
        public double operatingHours = 10;
        public double monthlySalesTarget = 100;
        public double sellingPrice = 18000;
    }

    /** Angka awal untuk akun baru. Nol, supaya tidak ada proyeksi karangan. */
    public static class CashFlowSettings {
        public double startingBalance = 0;
        public double monthlyIncome = 0;
        public double monthlyExpenses = 0;
        /** Lama prediksi (bulan) yang terakhir dihitung; 0 = belum pernah dihitung. */
        public int forecastMonths = 0;
        /** Saldo akhir prediksi terakhir; dihitung dinamis dari asumsi, tidak disimpan di DB 3NF. */
        public double forecastResult = 0;
    }
}
