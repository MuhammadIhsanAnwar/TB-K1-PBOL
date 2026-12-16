package warungaju;

import java.awt.*;
import java.util.List;
import javax.swing.*;

public class LaporanPanel extends JPanel {
    public LaporanPanel(MainFrame f) {
        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));

        add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Laporan Keuangan</h1><font color='#C8D0FF'>Ringkasan laba rugi, arus kas, dan posisi keuangan usaha</font></html>"), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(UI.BG_DARK);
        tabs.setForeground(UI.TEXT_LIGHT);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        // Polimorfisme: semua laporan diperlakukan sama lewat tipe Laporan.
        for (Laporan laporan : f.laporan.semua()) {
            tabs.addTab(laporan.judul(), panelLaporan(laporan));
        }

        add(tabs, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        JButton editLiabilities = UI.secondaryButton("Input Liabilitas");
        editLiabilities.addActionListener(event -> inputLiabilitas(f));
        actions.add(editLiabilities);
        JButton editEquity = UI.secondaryButton("Input Ekuitas");
        editEquity.addActionListener(event -> inputEkuitas(f));
        actions.add(editEquity);
        JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        exportPdf.addActionListener(event -> exportPdf(f));
        actions.add(exportPdf);
        JButton exportExcel = UI.secondaryButton("Ekspor Excel");
        exportExcel.addActionListener(event -> exportExcel(f));
        actions.add(exportExcel);
        add(actions, BorderLayout.SOUTH);
    }

    private void inputLiabilitas(MainFrame frame) {
        WorkspaceData.BalanceSheetSettings settings = frame.workspace.balanceSheet;
        double liabilitas = settings.liabilities == null ? 0 : settings.liabilities;
        JTextField liabilityField = UI.input(UI.money(liabilitas));
        JPanel form = UI.formGrid();
        UI.field(form, new GridBagConstraints(), "Total Liabilitas (utang)", liabilityField, 0);

        JLabel help = UI.htmlLabel("<html>Masukkan total kewajiban atau utang usaha. "
            + "Nilai Liabilitas tidak boleh negatif.</html>");
        int answer = JOptionPane.showConfirmDialog(this, new Object[]{help, form},
            "Input Liabilitas", JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        try {
            settings.liabilities = parseBalanceAmount(
                liabilityField.getText(), "Liabilitas", false);
            frame.persistWorkspace();
        } catch (ValidasiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Input Liabilitas tidak valid", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void inputEkuitas(MainFrame frame) {
        WorkspaceData.BalanceSheetSettings settings = frame.workspace.balanceSheet;
        double totalAset = new LaporanNeraca(frame.transaksi, frame.produk).totalAset();
        double liabilitas = settings.liabilities == null ? 0 : settings.liabilities;
        double ekuitas = settings.equity == null ? totalAset - liabilitas : settings.equity;
        JTextField equityField = UI.input(UI.money(ekuitas));
        JPanel form = UI.formGrid();
        UI.field(form, new GridBagConstraints(), "Total Ekuitas (modal)", equityField, 0);

        JLabel help = UI.htmlLabel("<html>Masukkan modal atau ekuitas usaha. "
            + "Ekuitas boleh bernilai negatif. Agar neraca seimbang, "
            + "Liabilitas + Ekuitas harus sama dengan Total Aset.</html>");
        int answer = JOptionPane.showConfirmDialog(this, new Object[]{help, form},
            "Input Ekuitas", JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        try {
            settings.equity = parseBalanceAmount(
                equityField.getText(), "Ekuitas", true);
            frame.persistWorkspace();
        } catch (ValidasiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Input Ekuitas tidak valid", JOptionPane.WARNING_MESSAGE);
        }
    }

    static double parseBalanceAmount(String text, String label, boolean allowNegative) {
        String normalized = text == null ? "" : text.trim()
            .replace("Rp", "").replace("rp", "").replace(" ", "")
            .replace(".", "").replace(",", ".");
        if (!normalized.matches("-?\\d+(\\.\\d+)?")) {
            throw new ValidasiException(label
                + " harus berupa angka rupiah, misalnya Rp 1.500.000.");
        }

        double value = Double.parseDouble(normalized);
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new ValidasiException(label + " harus berupa angka yang valid.");
        }
        if (!allowNegative && value < 0) {
            throw new ValidasiException("Liabilitas tidak boleh bernilai negatif.");
        }
        return value;
    }

    private void exportPdf(MainFrame frame) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File chosen = chooser.getSelectedFile();
        java.io.File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")
            ? chosen : new java.io.File(chosen.getAbsolutePath() + ".pdf");
        try { PdfExportService.laporan(file, frame.laporan.semua()); JOptionPane.showMessageDialog(this, "Laporan PDF berhasil dibuat."); }
        catch (java.io.IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor PDF gagal: " + ex.getMessage(), "Ekspor gagal", JOptionPane.ERROR_MESSAGE); }
    }

    private void exportExcel(MainFrame frame) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File chosen = chooser.getSelectedFile();
        java.io.File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx")
            ? chosen : new java.io.File(chosen.getAbsolutePath() + ".xlsx");
        try {
            new ExcelService().eksporLaporan(file, frame.laporan.semua());
            JOptionPane.showMessageDialog(this, "Laporan Excel berhasil dibuat.");
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, "Ekspor Excel gagal: " + ex.getMessage(),
                "Ekspor gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel panelLaporan(Laporan laporan) {
        List<Laporan.Baris> baris = laporan.baris();

        JPanel panel = UI.glassPanel();
        panel.setLayout(new GridLayout(baris.size(), 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));

        for (Laporan.Baris b : baris) {
            addLabelValuePair(panel, b.label, UI.money(b.nilai), b.penekanan);
        }
        return panel;
    }

    private void addLabelValuePair(JPanel panel, String label, String value, boolean penekanan) {
        JLabel lbl = new JLabel(label);
        lbl.setForeground(UI.TEXT_LIGHT);
        if (penekanan) lbl.setFont(new Font(UI.FONT, Font.BOLD, 14));
        panel.add(lbl);

        JLabel val = new JLabel(value);
        val.setForeground(penekanan ? UI.ACCENT : UI.TEXT_LIGHT);
        val.setFont(new Font(UI.FONT, Font.BOLD, penekanan ? 17 : 14));
        panel.add(val);
    }
}
