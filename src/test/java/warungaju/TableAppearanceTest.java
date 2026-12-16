package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.junit.jupiter.api.Test;

class TableAppearanceTest {
    @Test
    void tableViewportHasAnOpaqueMatchingBackground() {
        JTable table = new JTable(new DefaultTableModel(new String[]{"Produk"}, 0));
        UI.styleTable(table);

        JScrollPane scrollPane = UI.scrollPane(table);

        assertTrue(scrollPane.getViewport().isOpaque());
        assertEquals(table.getBackground(), scrollPane.getViewport().getBackground());
    }

    @Test
    void unusedViewportAreaIsPaintedWithASolidBackground() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            DefaultTableModel model = new DefaultTableModel(
                new String[]{"Produk", "Biaya", "Harga", "Stok", "HPP", "Margin"}, 0);
            for (int i = 0; i < 10; i++) {
                model.addRow(new Object[]{"Produk " + i, "Rp 1.000", "Rp 2.000", 10, "Rp 1.000", "50%"});
            }
            JTable table = new JTable(model);
            UI.styleTable(table);
            for (int i = 0; i < table.getColumnCount(); i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(60);
                table.getColumnModel().getColumn(i).setWidth(60);
            }

            JScrollPane scrollPane = UI.scrollPane(table);
            scrollPane.setSize(720, 300);
            scrollPane.doLayout();
            BufferedImage image = new BufferedImage(720, 300, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            scrollPane.paint(graphics);
            graphics.dispose();

            int background = table.getBackground().getRGB();
            for (int y = 45; y < 299; y++) {
                assertEquals(background, image.getRGB(650, y), "Unexpected viewport mark at y=" + y);
            }
        });
    }

    @Test
    void paginatedTableColumnsFillTheResizedViewport() throws Exception {
        AtomicReference<JTable> tableReference = new AtomicReference<>();
        AtomicReference<JScrollPane> scrollPaneReference = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            DefaultTableModel model = new DefaultTableModel(
                new String[]{"Produk", "Biaya", "Harga", "Stok", "HPP", "Margin"}, 0);
            JTable table = new JTable(model);
            UI.styleTable(table);
            JPanel panel = UI.paginatedTable(table);
            panel.setSize(720, 300);
            panel.doLayout();
            for (Component component : panel.getComponents()) {
                if (component instanceof JScrollPane) {
                    scrollPaneReference.set((JScrollPane) component);
                }
            }
            scrollPaneReference.get().doLayout();
            tableReference.set(table);
        });

        SwingUtilities.invokeAndWait(() -> {
            JTable table = tableReference.get();
            JScrollPane scrollPane = scrollPaneReference.get();
            int viewportWidth = scrollPane.getViewport().getExtentSize().width;

            assertTrue(viewportWidth > 0);
            assertEquals(viewportWidth, table.getColumnModel().getTotalColumnWidth());
        });
    }
}
