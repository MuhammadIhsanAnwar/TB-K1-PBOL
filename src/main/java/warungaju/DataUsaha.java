package warungaju;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ringkasan yang diturunkan dari data nyata, bukan angka asumsi tetap. */
final class DataUsaha {
    private DataUsaha() { }
    static double pemasukanBulananRata(List<Transaksi> data) { return rata(data, Transaksi.PEMASUKAN); }
    static double pengeluaranBulananRata(List<Transaksi> data) { return rata(data, Transaksi.PENGELUARAN); }
    private static double rata(List<Transaksi> data, String type) {
        Map<YearMonth, Double> months = new HashMap<YearMonth, Double>();
        for (Transaksi item : data) if (type.equals(item.getJenis())) {
            YearMonth month = YearMonth.from(item.getTanggal()); Double old = months.get(month);
            months.put(month, (old == null ? 0D : old) + item.getNominal());
        }
        if (months.isEmpty()) return 0; double total = 0; for (double value : months.values()) total += value;
        return total / months.size();
    }
    static double rataHppUnit(List<Produk> products) {
        if (products.isEmpty()) return 0; double total = 0; for (Produk product : products) total += product.getHpp(); return total / products.size();
    }
    static double rataHargaJualUnit(List<Produk> products) {
        if (products.isEmpty()) return 0; double total = 0; for (Produk product : products) total += product.getHargaJual(); return total / products.size();
    }
}
