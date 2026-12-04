package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ProdukTest {
    @Test
    void calculatesCostAndMarginThroughPerhitungan() {
        Produk produk = new Produk("Kopi", 2000, 10000, 5);
        Perhitungan perhitungan = produk;

        assertEquals(2000, produk.getHpp(), 0.001);
        assertEquals(80, produk.getMargin(), 0.001);
        assertEquals(2000, perhitungan.hitung(), 0.001);
        assertEquals("HPP per unit", perhitungan.label());
    }

    @Test
    void rejectsNegativeStockAndZeroSellingPrice() {
        assertThrows(ValidasiException.class, () -> new Produk("Kopi", 100, 100, -1));
        assertThrows(ValidasiException.class, () -> new Produk("Kopi", 100, 0, 1));
    }

    @Test
    void adjustsStockAndPreventsInsufficientStock() {
        Produk produk = new Produk("Kopi", 2000, 10000, 5);
        produk.kurangiStok(3);
        assertEquals(2, produk.getStok());
        assertThrows(ValidasiException.class, () -> produk.kurangiStok(3));
        produk.tambahStok(4);
        assertEquals(6, produk.getStok());
        assertThrows(ValidasiException.class, () -> produk.tambahStok(0));
    }
}
