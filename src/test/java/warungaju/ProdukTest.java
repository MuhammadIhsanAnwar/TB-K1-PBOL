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
    void appliesConfiguredHppFormulaToUnitCost() {
        Produk produk = new Produk("Kopi", 2000, 10000, 5);
        produk.setHppFormula("(biaya + 500) * 2");

        assertEquals(5000, produk.getHpp(), 0.001);
        assertEquals(50, produk.getMargin(), 0.001);

        produk.setBiayaProduksi(2500);
        assertEquals(6000, produk.getHpp(), 0.001);
    }

    @Test
    void rejectsInvalidFormulaWithoutReplacingExistingFormula() {
        Produk produk = new Produk("Kopi", 2000, 10000, 5);
        produk.setHppFormula("biaya + 500");

        assertThrows(ValidasiException.class, () -> produk.setHppFormula("biaya / 0"));
        assertEquals(2500, produk.getHpp(), 0.001);
    }

    @Test
    void validatesSyntaxIndependentlyFromAnArbitrarySampleCost() {
        Produk produk = new Produk("Kopi", 5000, 10000, 5);
        produk.setHppFormula("(biaya - 10000) / (biaya - 10000)");

        assertEquals(1, produk.getHpp(), 0.001);
    }
}
