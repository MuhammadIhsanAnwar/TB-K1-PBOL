package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class LaporanTest {
    private final Transaksi penjualan = new Transaksi(LocalDate.of(2026, 1, 15),
        Transaksi.PEMASUKAN, "Penjualan", 1000, 400, "Pesanan", "Kopi");
    private final Transaksi biaya = new Transaksi(LocalDate.of(2026, 1, 15),
        Transaksi.PENGELUARAN, "Operasional", 200, "Listrik");

    @Test
    void laporanLabaRugiUsesTransactionCostAndExpense() {
        Laporan.Baris labaBersih = new LaporanLabaRugi(Arrays.asList(penjualan, biaya))
            .baris().get(4);

        assertEquals("Laba bersih", labaBersih.label);
        assertEquals(400, labaBersih.nilai, 0.001);
        assertTrue(labaBersih.penekanan);
    }

    @Test
    void laporanArusKasSubtractsCashOutflow() {
        Laporan.Baris arusBersih = new LaporanArusKas(Arrays.asList(penjualan, biaya))
            .baris().get(2);

        assertEquals("Arus kas bersih", arusBersih.label);
        assertEquals(800, arusBersih.nilai, 0.001);
    }

    @Test
    void laporanNeracaIncludesRemainingInventoryAtCost() {
        Produk produk = new Produk("Kopi", 400, 1000, 5, 1);
        Laporan.Baris totalAset = new LaporanNeraca(Arrays.asList(penjualan, biaya),
            Collections.singletonList(produk)).baris().get(2);

        assertEquals("Total aset", totalAset.label);
        assertEquals(2800, totalAset.nilai, 0.001);
    }

    @Test
    void laporanNeracaUsesEnteredLiabilitiesAndEquityAndShowsDifference() {
        Produk produk = new Produk("Kopi", 400, 1000, 5, 1);
        java.util.List<Laporan.Baris> rows = new LaporanNeraca(
            Arrays.asList(penjualan, biaya), Collections.singletonList(produk),
            500.0, 2200.0).baris();

        assertEquals("Liabilitas", rows.get(3).label);
        assertEquals(500, rows.get(3).nilai, 0.001);
        assertEquals("Ekuitas", rows.get(4).label);
        assertEquals(2200, rows.get(4).nilai, 0.001);
        assertEquals(2700, rows.get(5).nilai, 0.001);
        assertEquals(100, rows.get(6).nilai, 0.001);
        assertTrue(rows.get(6).penekanan);
    }

    @Test
    void legacyBalanceSheetDefaultsToBalancedAssets() {
        Produk produk = new Produk("Kopi", 400, 1000, 5, 1);
        java.util.List<Laporan.Baris> rows = new LaporanNeraca(
            Arrays.asList(penjualan, biaya), Collections.singletonList(produk)).baris();

        assertEquals(0, rows.get(3).nilai, 0.001);
        assertEquals(2800, rows.get(4).nilai, 0.001);
        assertEquals(0, rows.get(6).nilai, 0.001);
        assertFalse(rows.get(6).penekanan);
    }

    @Test
    void parsesBalanceSheetMoneyAndRejectsNegativeLiabilities() {
        assertEquals(1500000, LaporanPanel.parseBalanceAmount(
            "Rp 1.500.000", "Liabilitas", false), 0.001);
        assertEquals(-250000, LaporanPanel.parseBalanceAmount(
            "-Rp 250.000", "Ekuitas", true), 0.001);
        org.junit.jupiter.api.Assertions.assertThrows(ValidasiException.class,
            () -> LaporanPanel.parseBalanceAmount("-Rp 1.000", "Liabilitas", false));
    }
}
