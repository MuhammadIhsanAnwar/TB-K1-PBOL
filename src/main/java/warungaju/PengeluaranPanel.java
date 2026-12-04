package warungaju;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Pencatatan biaya usaha dan impor Excel yang langsung memengaruhi arus kas/laba. */
public class PengeluaranPanel extends JPanel {
    private final MainFrame frame;
    private final DefaultTableModel model = new DefaultTableModel(
        new String[] {"Tanggal", "Kategori", "Nominal", "Keterangan"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final FilterPeriodePanel filterPeriode;

    public PengeluaranPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(18, 18)); setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        JPanel top = new JPanel(new BorderLayout(12, 12)); top.setOpaque(false);
        top.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Pengeluaran</h1><font color='#C8D0FF'>Catat biaya operasional, pembelian, dan biaya usaha dari Excel.</font></html>"), BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); actions.setOpaque(false);
        JButton add = UI.button("Tambah Pengeluaran");
        JButton delete = UI.secondaryButton("Hapus");
        JButton template = UI.secondaryButton("Template Excel");
        JButton importButton = UI.secondaryButton("Impor Pengeluaran Excel");
        JButton exportExcel = UI.secondaryButton("Ekspor Excel"); JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        actions.add(add); actions.add(delete); actions.add(template); actions.add(importButton); actions.add(exportExcel); actions.add(exportPdf);
        for (Transaksi item : frame.transaksi) if (Transaksi.PENGELUARAN.equals(item.getJenis())) addRow(item);
        java.util.List<java.time.LocalDate> dates = new java.util.ArrayList<>();
        for (Transaksi item : frame.transaksi) {
            if (Transaksi.PENGELUARAN.equals(item.getJenis())) dates.add(item.getTanggal());
        }
        filterPeriode = new FilterPeriodePanel(dates, this::applyFilter);
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new javax.swing.BoxLayout(controls, javax.swing.BoxLayout.Y_AXIS));
        controls.add(filterPeriode);
        controls.add(actions);
        top.add(controls, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); UI.styleTable(table);
        add(UI.paginatedTable(table), BorderLayout.CENTER);
        add.addActionListener(event -> addExpense()); delete.addActionListener(event -> deleteSelected());
        template.addActionListener(event -> template()); importButton.addActionListener(event -> importExpenses()); exportExcel.addActionListener(event -> export(false)); exportPdf.addActionListener(event -> export(true));
    }
    private void applyFilter() {
        if (filterPeriode.semuaDipilih()) {
            UI.setTableFilter(table, null);
        } else {
            UI.setTableFilter(table, filterPeriode.filterTabel(0));
        }
    }
    private void addRow(Transaksi item) { model.addRow(rowData(item)); }
    private Object[] rowData(Transaksi item) {
        return new Object[] {item.getTanggal(), item.getKategori(), UI.money(item.getNominal()), item.getKeterangan()};
    }
    /** Ubah baris tabel (indeks tampilan) menjadi objek di frame.transaksi. */
    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih satu baris pengeluaran dulu.",
                "Belum ada yang dipilih", JOptionPane.INFORMATION_MESSAGE);
            return -1;
        }
        int index = table.convertRowIndexToModel(viewRow);
        if (index < 0 || index >= model.getRowCount()) return -1;
        return index;
    }
    /** Ambil object Transaksi pengeluaran ke-n (urutan sama dengan model). */
    private Transaksi pengeluaranKe(int index) {
        int seen = -1;
        for (Transaksi item : frame.transaksi) {
            if (!Transaksi.PENGELUARAN.equals(item.getJenis())) continue;
            if (++seen == index) return item;
        }
        return null;
    }
    private void deleteSelected() {
        int index = selectedIndex();
        if (index < 0) return;
        Transaksi target = pengeluaranKe(index);
        if (target == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
            "Hapus pengeluaran ini?\n" + target.getKategori() + "  -  " + UI.money(target.getNominal())
                + "\n" + target.getKeterangan(),
            "Konfirmasi hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        frame.transaksi.remove(target);   // 1) data utama
        model.removeRow(index);           // 2) tampilan
        frame.persistWorkspace(() ->      // 3) kirim ke Supabase
            JOptionPane.showMessageDialog(this, "Pengeluaran dihapus dan disinkronkan."));
    }
    private void addExpense() {
        javax.swing.JTextField category = UI.input("Operasional"); javax.swing.JTextField amount = UI.input(""); javax.swing.JTextField note = UI.input("");
        JPanel form = UI.formGrid(); java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        UI.field(form, c, "Kategori", category, 0); UI.field(form, c, "Nominal", amount, 1); UI.field(form, c, "Keterangan", note, 2);
        if (JOptionPane.showConfirmDialog(this, form, "Tambah Pengeluaran", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            double value = TransaksiPanel.parseNominal(amount.getText());
            Transaksi item = new Transaksi(java.time.LocalDate.now(), Transaksi.PENGELUARAN, category.getText(), value, note.getText());
            frame.transaksi.add(item); addRow(item); frame.persistWorkspace();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Nominal pengeluaran harus berupa angka yang valid.", "Validasi", JOptionPane.WARNING_MESSAGE);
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
        File selected = chooser.getSelectedFile();
        String ext = pdf ? ".pdf" : ".xlsx";
        File file = selected.getName().toLowerCase(java.util.Locale.ROOT).endsWith(ext)
            ? selected : new File(selected.getAbsolutePath() + ext);
        java.util.List<Transaksi> filtered = new java.util.ArrayList<>();
        for (Transaksi item : frame.transaksi) {
            if (Transaksi.PENGELUARAN.equals(item.getJenis()) && filterPeriode.cocok(item.getTanggal())) {
                filtered.add(item);
            }
        }
        try {
            if (pdf) {
                PdfExportService.pengeluaran(file, filtered, filterPeriode.deskripsiPeriode());
            } else {
                java.util.List<Object[]> rows = new java.util.ArrayList<>();
                for (Transaksi item : filtered) {
                    rows.add(new Object[]{item.getTanggal(), item.getKategori(), item.getNominal(), item.getKeterangan()});
                }
                String[] headers = {"Tanggal", "Kategori", "Nominal", "Keterangan"};
                DataExportService.excel(file, "Pengeluaran", headers, rows);
            }
            JOptionPane.showMessageDialog(this, "Data pengeluaran berhasil diekspor.");
        }
        catch (IOException ex) { error(ex); }
    }
    private void error(Exception ex) { JOptionPane.showMessageDialog(this, "Proses gagal: " + ex.getMessage(), "Pengeluaran", JOptionPane.ERROR_MESSAGE); }
}
