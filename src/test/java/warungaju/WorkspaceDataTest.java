package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class WorkspaceDataTest {
    @Test
    void preservesBalanceSheetInputsAndKeepsLegacyDefaultsUnconfigured() {
        WorkspaceData legacy = new WorkspaceData();
        legacy.balanceSheet = null;
        legacy.normalize();

        assertNotNull(legacy.balanceSheet);
        assertNull(legacy.balanceSheet.liabilities);
        assertNull(legacy.balanceSheet.equity);

        WorkspaceData configured = new WorkspaceData();
        configured.balanceSheet.liabilities = 5000.0;
        configured.balanceSheet.equity = 15000.0;
        configured.normalize();

        assertEquals(5000, configured.balanceSheet.liabilities, 0.001);
        assertEquals(15000, configured.balanceSheet.equity, 0.001);
    }

    @Test
    void normalizesLegacyWorkspaceAndAppliesSavedHppFormulaToProducts() {
        WorkspaceData legacy = new WorkspaceData();
        legacy.hppFormula = null;
        legacy.normalize();
        assertEquals(HppFormula.DEFAULT_FORMULA, legacy.hppFormula);

        WorkspaceData workspace = new WorkspaceData();
        workspace.hppFormula = "biaya * 1.25";
        WorkspaceData.ProductData product = new WorkspaceData.ProductData();
        product.name = "Kopi";
        product.productionCost = 2000;
        product.sellingPrice = 5000;
        product.stock = 4;
        workspace.products.add(product);
        workspace.normalize();

        assertEquals(2500, workspace.toProducts().get(0).getHpp(), 0.001);
    }
}
