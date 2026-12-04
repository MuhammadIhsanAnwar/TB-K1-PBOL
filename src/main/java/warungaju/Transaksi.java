package warungaju;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Satu baris pemasukan atau pengeluaran usaha.
 *
 * Semua nilai divalidasi di constructor (encapsulation), jadi object Transaksi
 * tidak mungkin bernominal negatif atau berjenis asing, baik data dibuat dari
 * form, impor Excel, maupun muatan Supabase.
 */
public class Transaksi {

    /** Dua jenis yang dikenali laporan. */
    public static final String PEMASUKAN = "Pemasukan";
    public static final String PENGELUARAN = "Pengeluaran";

    private final String id, kategoriId, produkId;
    private final LocalDate tanggal;
    private final String jenis, kategori, keterangan, produk;
    private final double nominal, hpp;
    /** Jumlah unit untuk penjualan terkait produk (manual atau impor Excel). */
    private final int jumlahProduk;

    public Transaksi(LocalDate tanggal, String jenis, String kategori, double nominal, String keterangan) {
        this(null, tanggal, jenis, null, kategori, nominal, 0, keterangan, null, "", 0);
    }

    public Transaksi(LocalDate tanggal, String jenis, String kategori, double nominal, double hpp,
                     String keterangan, String produk) {
        this(null, tanggal, jenis, null, kategori, nominal, hpp, keterangan, null, produk, 0);
    }

    public Transaksi(LocalDate tanggal, String jenis, String kategori, double nominal, double hpp,
                     String keterangan, String produk, int jumlahProduk) {
        this(null, tanggal, jenis, null, kategori, nominal, hpp, keterangan, null, produk, jumlahProduk);
    }

    public Transaksi(String id, LocalDate tanggal, String jenis, String kategoriId, String kategori,
                     double nominal, double hpp, String keterangan, String produkId,
                     String produk, int jumlahProduk) {
        this.id = (id == null || id.trim().isEmpty()) ? UUID.randomUUID().toString() : id.trim();
        this.kategoriId = kategoriId == null ? "" : kategoriId.trim();
        this.produkId = produkId == null ? "" : produkId.trim();
        this.tanggal = periksaTanggal(tanggal);
        this.jenis = periksaJenis(jenis);
        this.kategori = periksaTeks(kategori, "Kategori");
        this.nominal = periksaNominal(nominal);
        this.hpp = periksaHpp(hpp);
        this.keterangan = keterangan == null ? "" : keterangan.trim();
        this.produk = produk == null ? "" : produk.trim();
        if (jumlahProduk < 0) {
            throw new ValidasiException("Jumlah produk transaksi tidak boleh negatif.");
        }
        this.jumlahProduk = jumlahProduk;
    }

    public String getId(){return id;} public String getKategoriId(){return kategoriId;} public String getProdukId(){return produkId;}
    public LocalDate getTanggal(){return tanggal;} public String getJenis(){return jenis;} public String getKategori(){return kategori;}
    public double getNominal(){return nominal;} public double getHpp(){return hpp;} public String getKeterangan(){return keterangan;} public String getProduk(){return produk;} public int getJumlahProduk(){return jumlahProduk;}

    public Transaksi withProdukRef(String newProdukId, String newProdukNama) {
        return new Transaksi(id, tanggal, jenis, kategoriId, kategori, nominal, hpp,
            keterangan, newProdukId, newProdukNama, jumlahProduk);
    }

    // ---------- Validasi ----------

    private static LocalDate periksaTanggal(LocalDate nilai) {
        if (nilai == null) {
            throw new ValidasiException("Tanggal transaksi tidak boleh kosong.");
        }
        return nilai;
    }

    private static String periksaJenis(String nilai) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new ValidasiException("Jenis transaksi tidak boleh kosong.");
        }
        String bersih = nilai.trim();
        if (!PEMASUKAN.equals(bersih) && !PENGELUARAN.equals(bersih)) {
            throw new ValidasiException(
                "Jenis transaksi harus \"" + PEMASUKAN + "\" atau \"" + PENGELUARAN + "\".");
        }
        return bersih;
    }

    private static String periksaTeks(String nilai, String label) {
        if (nilai == null || nilai.trim().isEmpty()) {
            throw new ValidasiException(label + " tidak boleh kosong.");
        }
        return nilai.trim();
    }

    private static double periksaNominal(double nilai) {
        if (Double.isNaN(nilai) || Double.isInfinite(nilai)) {
            throw new ValidasiException("Nominal transaksi harus berupa angka yang valid.");
        }
        if (nilai <= 0) {
            throw new ValidasiException("Nominal transaksi harus lebih dari 0.");
        }
        return nilai;
    }

    private static double periksaHpp(double nilai) {
        if (Double.isNaN(nilai) || Double.isInfinite(nilai)) {
            throw new ValidasiException("HPP transaksi harus berupa angka yang valid.");
        }
        if (nilai < 0) {
            throw new ValidasiException("HPP transaksi tidak boleh negatif.");
        }
        return nilai;
    }
}
