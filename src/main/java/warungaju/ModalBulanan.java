package warungaju;

import java.time.YearMonth;
import java.util.UUID;

/**
 * Modal awal untuk satu periode Bulan & Tahun tertentu.
 * Tercatat sebagai komponen kas masuk pada periode terkait.
 */
public class ModalBulanan {

    private final String id;
    private final int tahun;
    private final int bulan;
    private double nominal;
    private String keterangan;

    public ModalBulanan(int tahun, int bulan, double nominal, String keterangan) {
        this(null, tahun, bulan, nominal, keterangan);
    }

    public ModalBulanan(String id, int tahun, int bulan, double nominal, String keterangan) {
        this.id = (id == null || id.trim().isEmpty()) ? UUID.randomUUID().toString() : id.trim();
        if (tahun < 2000 || tahun > 2100) {
            throw new ValidasiException("Tahun modal awal harus antara 2000 dan 2100.");
        }
        if (bulan < 1 || bulan > 12) {
            throw new ValidasiException("Bulan modal awal harus antara 1 dan 12.");
        }
        this.tahun = tahun;
        this.bulan = bulan;
        setNominal(nominal);
        setKeterangan(keterangan);
    }

    public String getId() {
        return id;
    }

    public int getTahun() {
        return tahun;
    }

    public int getBulan() {
        return bulan;
    }

    public YearMonth getPeriode() {
        return YearMonth.of(tahun, bulan);
    }

    public double getNominal() {
        return nominal;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setNominal(double nominal) {
        if (Double.isNaN(nominal) || Double.isInfinite(nominal)) {
            throw new ValidasiException("Nominal modal awal harus berupa angka yang valid.");
        }
        if (nominal < 0) {
            throw new ValidasiException("Nominal modal awal tidak boleh negatif.");
        }
        this.nominal = nominal;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan == null ? "" : keterangan.trim();
    }

    /**
     * Rumus Saldo Kas Bulanan:
     * (Modal Awal Bulan + Total Pemasukan Transaksi) - Total Pengeluaran.
     */
    public static double hitungSaldoKas(double modalAwal, double totalPemasukan, double totalPengeluaran) {
        return (modalAwal + totalPemasukan) - totalPengeluaran;
    }
}
