package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class PdfAndChartTest {

    @Test
    void exportsFilteredTransactionsAndExpensesToStructuredPdf() throws Exception {
        List<Transaksi> transactions = new ArrayList<>();
        for (int i = 1; i <= 35; i++) {
            transactions.add(new Transaksi(LocalDate.of(2026, 11, (i % 28) + 1),
                Transaksi.PEMASUKAN, "Penjualan", 25000 * i, 10000 * i,
                "Penjualan #" + i, "Kopi", i));
        }
        List<Transaksi> expenses = Arrays.asList(
            new Transaksi(LocalDate.of(2026, 11, 2), Transaksi.PENGELUARAN, "Operasional", 150000, "Listrik"),
            new Transaksi(LocalDate.of(2026, 11, 5), Transaksi.PENGELUARAN, "Bahan baku", 250000, "Biji kopi")
        );

        File txPdf = File.createTempFile("warungaju-tx", ".pdf");
        File expPdf = File.createTempFile("warungaju-exp", ".pdf");
        File emptyPdf = File.createTempFile("warungaju-empty", ".pdf");
        try {
            PdfExportService.transaksi(txPdf, transactions, "November 2026");
            PdfExportService.pengeluaran(expPdf, expenses, "November 2026");
            PdfExportService.pengeluaran(emptyPdf, Collections.<Transaksi>emptyList(), "Desember 2026");

            try (PDDocument doc = PDDocument.load(txPdf)) {
                assertTrue(doc.getNumberOfPages() >= 2);
                String text = new PDFTextStripper().getText(doc);
                assertTrue(text.contains("Laporan Data Transaksi"));
                assertTrue(text.contains("Periode: November 2026"));
                assertTrue(text.contains("Total Pemasukan"));
                assertTrue(text.contains("Total HPP"));
            }

            try (PDDocument doc = PDDocument.load(expPdf)) {
                assertEquals(1, doc.getNumberOfPages());
                String text = new PDFTextStripper().getText(doc);
                assertTrue(text.contains("Laporan Data Pengeluaran"));
                assertTrue(text.contains("Rp 400.000"));
            }

            try (PDDocument doc = PDDocument.load(emptyPdf)) {
                assertEquals(1, doc.getNumberOfPages());
                String text = new PDFTextStripper().getText(doc);
                assertTrue(text.contains("Tidak ada data pada periode yang dipilih"));
            }
        } finally {
            txPdf.delete();
            expPdf.delete();
            emptyPdf.delete();
        }
    }

    @Test
    void aggregatesMonthlyChartDataCorrectly() {
        List<Transaksi> data = Arrays.asList(
            new Transaksi(LocalDate.of(2026, 1, 10), Transaksi.PEMASUKAN, "Penjualan", 1_000_000, 400_000, "", "Kopi", 10),
            new Transaksi(LocalDate.of(2026, 1, 15), Transaksi.PENGELUARAN, "Operasional", 300_000, ""),
            new Transaksi(LocalDate.of(2026, 2, 5), Transaksi.PEMASUKAN, "Penjualan", 200_000, ""),
            new Transaksi(LocalDate.of(2026, 2, 20), Transaksi.PENGELUARAN, "Sewa", 500_000, ""),
            new Transaksi(LocalDate.of(2025, 1, 10), Transaksi.PEMASUKAN, "Penjualan", 9_000_000, "")
        );

        List<GrafikKeuanganPanel.BulanData> hasil = GrafikKeuanganPanel.hitungBulanan(data, 2026);
        assertEquals(12, hasil.size());

        GrafikKeuanganPanel.BulanData jan = hasil.get(0);
        assertEquals(1_000_000, jan.pemasukan, 0.001);
        assertEquals(300_000, jan.pengeluaran, 0.001);
        assertEquals(700_000, jan.arusKas, 0.001);
        assertEquals(300_000, jan.labaBersih, 0.001);

        GrafikKeuanganPanel.BulanData feb = hasil.get(1);
        assertEquals(-300_000, feb.arusKas, 0.001);

        GrafikKeuanganPanel.BulanData mar = hasil.get(2);
        assertEquals(0, mar.pemasukan, 0.001);
        assertEquals(0, mar.pengeluaran, 0.001);
    }

    @Test
    void parsesIndonesianAndDecimalNominalFormatsSafely() {
        assertEquals(125000, TransaksiPanel.parseNominal("125000"), 0.001);
        assertEquals(125000, TransaksiPanel.parseNominal("125.000"), 0.001);
        assertEquals(12500.5, TransaksiPanel.parseNominal("12500.5"), 0.001);
        assertEquals(1500000.75, TransaksiPanel.parseNominal("Rp 1.500.000,75"), 0.001);
        assertThrows(ValidasiException.class, () -> TransaksiPanel.parseNominal("   "));
    }

    @Test
    void filterPeriodeMatchesBothDatesAndMonthlyCapitals() {
        FilterPeriodePanel filter = new FilterPeriodePanel(
            Arrays.asList(LocalDate.of(2026, 3, 10), LocalDate.of(2025, 11, 2)),
            () -> {});
        assertTrue(filter.semuaDipilih());
        assertEquals("Semua Periode", filter.deskripsiPeriode());
        assertTrue(filter.cocokPeriode(2026, 3));
        assertFalse(filter.cocok(null));
    }
}
