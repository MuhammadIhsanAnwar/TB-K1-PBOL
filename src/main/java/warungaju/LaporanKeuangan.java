package warungaju;

import java.util.ArrayList;
import java.util.List;

/**
 * Kumpulan laporan yang bisa dibuat dari data transaksi dan produk.
 *
 * Kelas ini yang memegang polymorphism: semua laporan disimpan sebagai
 * List<Laporan>, lalu UI memanggil judul() dan baris() tanpa instanceof.
 *
 * Dipertahankan juga pemasukan()/pengeluaran() karena DashboardPanel masih
 * memakainya.
 */
public class LaporanKeuangan {

    private final List<Transaksi> transaksi;
    private final List<Produk> produk;

    public LaporanKeuangan(List<Transaksi> transaksi, List<Produk> produk) {
        this.transaksi = transaksi == null ? new ArrayList<Transaksi>() : transaksi;
        this.produk = produk == null ? new ArrayList<Produk>() : produk;
    }

    /** Semua laporan yang tersedia, siap di-loop oleh UI. */
    public List<Laporan> semua() {
        return semua(transaksi);
    }

    /** Laporan yang dihitung hanya dari transaksi pada periode yang dipilih. */
    public List<Laporan> semua(List<Transaksi> data) {
        List<Laporan> result = new ArrayList<>();
        result.add(new LaporanLabaRugi(data));
        result.add(new LaporanArusKas(data));
        result.add(new LaporanNeraca(data, produk));
        return result;
    }

    /** Laporan periode yang menyertakan modal awal bulan ke dalam kas. */
    public List<Laporan> semua(List<Transaksi> data, double modalAwal) {
        List<Laporan> result = new ArrayList<>();
        result.add(new LaporanLabaRugi(data));
        result.add(new LaporanArusKas(data, modalAwal));
        result.add(new LaporanNeraca(data, produk, modalAwal));
        return result;
    }

    public double pemasukan() {
        return new LaporanArusKas(transaksi).baris().get(0).nilai;
    }

    public double pengeluaran() {
        return new LaporanArusKas(transaksi).baris().get(1).nilai;
    }
}
