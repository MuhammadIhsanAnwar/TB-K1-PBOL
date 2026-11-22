package warungaju;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Pencatatan biaya usaha dan impor Excel yang langsung memengaruhi arus kas/laba. */
public class PengeluaranPanel extends JPanel {
    private final MainFrame frame;
    private final DefaultTableModel model = new DefaultTableModel(
        new String[] {"Tanggal", "Kategori", "Nominal", "Keterangan"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    public PengeluaranPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(18, 18)); setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        JPanel top = new JPanel(new BorderLayout(12, 12)); top.setOpaque(false);
        top.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Pengeluaran</h1><font color='#C8D0FF'>Catat biaya operasional, pembelian, dan biaya usaha dari Excel.</font></html>"), BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); actions.setOpaque(false);
        JButton add = UI.button("Tambah Pengeluaran");
        JButton template = UI.secondaryButton("Template Excel");
        JButton importButton = UI.secondaryButton("Impor Pengeluaran Excel");
        JButton exportExcel = UI.secondaryButton("Ekspor Excel"); JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        actions.add(add); actions.add(template); actions.add(importButton); actions.add(exportExcel); actions.add(exportPdf); top.add(actions, BorderLayout.CENTER); add(top, BorderLayout.NORTH);
        for (Transaksi item : frame.transaksi) if (Transaksi.PENGELUARAN.equals(item.getJenis())) addRow(item);
        JTable table = new JTable(model); UI.styleTable(table); add(UI.paginatedTable(table), BorderLayout.CENTER);
        add.addActionListener(event -> addExpense()); template.addActionListener(event -> template()); importButton.addActionListener(event -> importExpenses()); exportExcel.addActionListener(event -> export(false)); exportPdf.addActionListener(event -> export(true));
    }
    private void addRow(Transaksi item) { model.addRow(new Object[] {item.getTanggal(), item.getKategori(), UI.money(item.getNominal()), item.getKeterangan()}); }
    private void addExpense() {
        javax.swing.JTextField category = UI.input("Operasional"); javax.swing.JTextField amount = UI.input(""); javax.swing.JTextField note = UI.input("");
        JPanel form = UI.formGrid(); java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        UI.field(form, c, "Kategori", category, 0); UI.field(form, c, "Nominal", amount, 1); UI.field(form, c, "Keterangan", note, 2);
        if (JOptionPane.showConfirmDialog(this, form, "Tambah Pengeluaran", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            double value = Double.parseDouble(amount.getText().trim().replace("Rp", "").replace(".", "").replace(",", "."));
            Transaksi item = new Transaksi(java.time.LocalDate.now(), Transaksi.PENGELUARAN, category.getText(), value, note.getText());
            frame.transaksi.add(item); addRow(item); frame.persistWorkspace();
        } catch (RuntimeException ex) { JOptionPane.showMessageDialog(this, "Pengeluaran tidak valid: " + ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE); }
    }
    private void template() {
        JFileChooser chooser = new JFileChooser(); if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile(); File file = selected.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx") ? selected : new File(selected.getAbsolutePath() + ".xlsx");
        try { new ExcelService().buatTemplatePengeluaran(file); JOptionPane.showMessageDialog(this, "Template pengeluaran berhasil dibuat."); }
        catch (IOException ex) { error(ex); }
    }
    private void importExpenses() {
        JFileChooser chooser = new JFileChooser(); if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            java.util.List<Transaksi> imported = new ExcelService().imporPengeluaran(chooser.getSelectedFile());
            if (imported.isEmpty()) { JOptionPane.showMessageDialog(this, "Tidak ada pengeluaran yang dapat diimpor."); return; }
            if (JOptionPane.showConfirmDialog(this, "Impor " + imported.size() + " pengeluaran?", "Konfirmasi impor", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            frame.transaksi.addAll(imported); for (Transaksi item : imported) addRow(item);
            frame.persistWorkspace(() -> JOptionPane.showMessageDialog(this, "Pengeluaran berhasil diimpor dan disimpan."));
        } catch (IOException ex) { error(ex); }
    }
    private void export(boolean pdf) {
        JFileChooser chooser = new JFileChooser(); if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile(); File file = new File(selected.getAbsolutePath() + (pdf ? ".pdf" : ".xlsx"));
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        for (Transaksi item : frame.transaksi) if (Transaksi.PENGELUARAN.equals(item.getJenis())) rows.add(new Object[]{item.getTanggal(), item.getKategori(), item.getNominal(), item.getKeterangan()});
        try { String[] headers = {"Tanggal", "Kategori", "Nominal", "Keterangan"}; if (pdf) DataExportService.pdf(file, "Pengeluaran", headers, rows); else DataExportService.excel(file, "Pengeluaran", headers, rows); JOptionPane.showMessageDialog(this, "Data pengeluaran berhasil diekspor."); }
        catch (IOException ex) { error(ex); }
    }
    private void error(Exception ex) { JOptionPane.showMessageDialog(this, "Proses gagal: " + ex.getMessage(), "Pengeluaran", JOptionPane.ERROR_MESSAGE); }
}
