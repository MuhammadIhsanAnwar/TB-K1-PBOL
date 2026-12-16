package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import org.junit.jupiter.api.Test;

class ProdukPanelTest {
    @Test
    void buildsHppFormulasFromPlainLanguageInputs() {
        String fixedCostFormula = ProdukPanel.formulaWithFixedAddition("2000");
        String percentageFormula = ProdukPanel.formulaWithPercentageAddition("10");

        assertEquals(12000, HppFormula.calculateHpp(fixedCostFormula, 10000), 0.001);
        assertEquals(11000, HppFormula.calculateHpp(percentageFormula, 10000), 0.001);
        assertEquals(10500, HppFormula.calculateHpp(
            ProdukPanel.formulaWithPercentageAddition("5,0"), 10000), 0.001);
    }

    @Test
    void rejectsUnclearHppBuilderInput() {
        assertThrows(ValidasiException.class,
            () -> ProdukPanel.formulaWithFixedAddition("Rp 2.000"));
        assertThrows(ValidasiException.class,
            () -> ProdukPanel.formulaWithPercentageAddition("sepuluh"));
    }

    @Test
    void selectedProductsMatchSortedAndFilteredTableRows() {
        Produk a = new Produk("A", 10, 20, 1);
        Produk b = new Produk("B", 10, 20, 1);
        Produk c = new Produk("C", 10, 20, 1);
        List<Produk> products = new ArrayList<>(Arrays.asList(a, b, c));
        DefaultTableModel model = new DefaultTableModel(new String[]{"Produk"}, 0);
        model.addRow(new Object[]{"A"});
        model.addRow(new Object[]{"B"});
        model.addRow(new Object[]{"C"});
        JTable table = new JTable(model);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        sorter.toggleSortOrder(0);
        sorter.setRowFilter(RowFilter.regexFilter("^(A|C)$", 0));
        table.setRowSelectionInterval(0, 1);

        List<Integer> selected = ProdukPanel.selectedProductIndices(table, products.size());
        Collections.sort(selected, Collections.reverseOrder());
        for (Integer index : selected) products.remove(index.intValue());

        assertEquals(2, selected.size());
        assertEquals(Arrays.asList(2, 0), selected);
        assertEquals(1, products.size());
        assertSame(b, products.get(0));
    }
}
