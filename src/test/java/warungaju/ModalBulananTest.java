package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModalBulananTest {

    @Test
    void validatesPeriodAndNominal() {
        ModalBulanan modal = new ModalBulanan(2026, 11, 5_000_000, "  Modal November  ");
        assertEquals(2026, modal.getTahun());
        assertEquals(11, modal.getBulan());
        assertEquals(5_000_000, modal.getNominal(), 0.001);
        assertEquals("Modal November", modal.getKeterangan());

        assertThrows(ValidasiException.class, () -> new ModalBulanan(1999, 1, 1000, ""));
        assertThrows(ValidasiException.class, () -> new ModalBulanan(2026, 0, 1000, ""));
        assertThrows(ValidasiException.class, () -> new ModalBulanan(2026, 13, 1000, ""));
        assertThrows(ValidasiException.class, () -> new ModalBulanan(2026, 5, -1, ""));
    }

    @Test
    void calculatesMonthlyCashBalanceAndReportsWithModalAwal() {
        double saldoKas = ModalBulanan.hitungSaldoKas(5_000_000, 3_200_000, 1_100_000);
        assertEquals(7_100_000, saldoKas, 0.001);

        Transaksi pemasukan = new Transaksi(LocalDate.of(2026, 11, 10),
            Transaksi.PEMASUKAN, "Penjualan", 3_200_000, 1_200_000, "Penjualan kopi", "Kopi", 10);
        Transaksi pengeluaran = new Transaksi(LocalDate.of(2026, 11, 12),
            Transaksi.PENGELUARAN, "Operasional", 1_100_000, "Listrik & sewa");
        Produk produk = new Produk("Kopi", 120_000, 320_000, 5);

        List<Laporan> laporan = new LaporanKeuangan(
            Arrays.asList(pemasukan, pengeluaran),
            Collections.singletonList(produk)
        ).semua(Arrays.asList(pemasukan, pengeluaran), 5_000_000);

        LaporanLabaRugi labaRugi = (LaporanLabaRugi) laporan.get(0);
        assertEquals(900_000, labaRugi.baris().get(4).nilai, 0.001);

        LaporanArusKas arusKas = (LaporanArusKas) laporan.get(1);
        assertEquals(4, arusKas.baris().size());
        assertEquals(5_000_000, arusKas.baris().get(0).nilai, 0.001);
        assertEquals(7_100_000, arusKas.baris().get(3).nilai, 0.001);

        LaporanNeraca neraca = (LaporanNeraca) laporan.get(2);
        assertEquals(7_100_000, neraca.baris().get(0).nilai, 0.001);
        assertEquals(600_000, neraca.baris().get(1).nilai, 0.001);
        assertEquals(7_700_000, neraca.baris().get(2).nilai, 0.001);
        assertTrue(neraca.baris().get(4).penekanan);
    }
}
