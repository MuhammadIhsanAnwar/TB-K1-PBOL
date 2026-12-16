package warungaju;

import java.util.List;

/**
 * Neraca sederhana: aset = liabilitas + ekuitas.
 *
 * Aset dihitung dari kas (pemasukan - pengeluaran) ditambah nilai stok produk
 * pada HPP saat ini. Liabilitas dan ekuitas dapat diisi melalui pengaturan
 * neraca; workspace lama otomatis memakai angka bawaan yang menyeimbangkan aset.
 */
public class LaporanNeraca extends Laporan {

    private final List<Produk> produk;
    private final Double liabilitasInput;
    private final Double ekuitasInput;

    public LaporanNeraca(List<Transaksi> data, List<Produk> produk) {
        this(data, produk, null, null);
    }

    public LaporanNeraca(List<Transaksi> data, List<Produk> produk,
            Double liabilitas, Double ekuitas) {
        super(data);
        this.produk = produk;
        this.liabilitasInput = liabilitas;
        this.ekuitasInput = ekuitas;
    }

    @Override
    public String judul() {
        return "Neraca Sederhana";
    }

    @Override
    public List<Baris> baris() {
        double kas = totalJenis("Pemasukan") - totalJenis("Pengeluaran");
        double stok = nilaiStok();
        double aset = totalAset();
        double liabilitas = liabilitasInput == null ? 0 : liabilitasInput;
        double ekuitas = ekuitasInput == null ? aset - liabilitas : ekuitasInput;
        double liabilitasDanEkuitas = liabilitas + ekuitas;
        double selisih = aset - liabilitasDanEkuitas;

        return list(
            new Baris("Kas", kas),
            new Baris("Nilai stok produk", stok),
            new Baris("Total aset", aset, true),
            new Baris("Liabilitas", liabilitas),
            new Baris("Ekuitas", ekuitas),
            new Baris("Total liabilitas dan ekuitas", liabilitasDanEkuitas, true),
            new Baris("Selisih neraca (idealnya Rp 0)", selisih, Math.abs(selisih) >= 0.5)
        );
    }

    double totalAset() {
        return totalJenis("Pemasukan") - totalJenis("Pengeluaran") + nilaiStok();
    }

    /** Nilai stok = sisa stok x HPP per unit. */
    private double nilaiStok() {
        if (produk == null) return 0;
        double total = 0;
        for (Produk p : produk) {
            total += p.getStok() * p.getHpp();
        }
        return total;
    }
}
