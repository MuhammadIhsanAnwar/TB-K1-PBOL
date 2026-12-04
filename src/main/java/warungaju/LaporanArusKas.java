package warungaju;

import java.util.List;

/**
 * Laporan arus kas sederhana: modal awal (opsional), kas masuk, kas keluar,
 * dan saldo/arus kas bersih.
 *
 * Nilai HPP tidak dikurangkan di sini karena pembelian bahan sudah tercatat
 * sebagai transaksi "Pengeluaran".
 */
public class LaporanArusKas extends Laporan {

    private final boolean sertakanModal;
    private final double modalAwal;

    public LaporanArusKas(List<Transaksi> data) {
        super(data);
        this.sertakanModal = false;
        this.modalAwal = 0;
    }

    public LaporanArusKas(List<Transaksi> data, double modalAwal) {
        super(data);
        this.sertakanModal = true;
        this.modalAwal = modalAwal;
    }

    @Override
    public String judul() {
        return "Laporan Arus Kas";
    }

    @Override
    public List<Baris> baris() {
        double masuk = totalJenis("Pemasukan");
        double keluar = totalJenis("Pengeluaran");

        if (!sertakanModal) {
            return list(
                new Baris("Kas masuk", masuk),
                new Baris("Kas keluar", keluar),
                new Baris("Arus kas bersih", masuk - keluar, true)
            );
        }

        double saldoKas = ModalBulanan.hitungSaldoKas(modalAwal, masuk, keluar);
        return list(
            new Baris("Modal awal bulan", modalAwal),
            new Baris("Kas masuk (transaksi)", masuk),
            new Baris("Kas keluar (pengeluaran)", keluar),
            new Baris("Saldo kas akhir", saldoKas, true)
        );
    }
}
