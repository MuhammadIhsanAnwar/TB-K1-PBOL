package warungaju;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class LaporanPanel extends JPanel {
    private final MainFrame frame;
    private final JTabbedPane tabs = new JTabbedPane();
    private final FilterPeriodePanel filterPeriode;
    private List<Laporan> laporanDitampilkan = new ArrayList<>();

    public LaporanPanel(MainFrame f) {
        this.frame = f;
        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));

        List<LocalDate> dates = new ArrayList<>();
        for (Transaksi transaksi : f.transaksi) dates.add(transaksi.getTanggal());
        filterPeriode = new FilterPeriodePanel(dates, this::tampilkanLaporan);

        tabs.setBackground(UI.BG_DARK);
        tabs.setForeground(UI.TEXT_LIGHT);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Laporan Keuangan</h1><font color='#C8D0FF'>Ringkasan laba rugi, arus kas, dan posisi keuangan usaha</font></html>"), BorderLayout.NORTH);
        header.add(filterPeriode, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        add(tabs, BorderLayout.CENTER);
        tampilkanLaporan();

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        exportPdf.addActionListener(event -> exportPdf(f));
        actions.add(exportPdf);
        JButton exportExcel = UI.secondaryButton("Ekspor Excel");
        exportExcel.addActionListener(event -> exportExcel(f));
        actions.add(exportExcel);
        add(actions, BorderLayout.SOUTH);
    }

    private void tampilkanLaporan() {
        List<Transaksi> transaksiPeriode = new ArrayList<>();
        for (Transaksi transaksi : frame.transaksi) {
            if (filterPeriode.cocok(transaksi.getTanggal())) transaksiPeriode.add(transaksi);
        }
        laporanDitampilkan = frame.laporan.semua(transaksiPeriode);
        tabs.removeAll();
        // Polimorfisme: semua laporan diperlakukan sama lewat tipe Laporan.
        for (Laporan laporan : laporanDitampilkan) {
            tabs.addTab(laporan.judul(), panelLaporan(laporan));
        }
        tabs.revalidate();
        tabs.repaint();
    }

    private void exportPdf(MainFrame frame) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File chosen = chooser.getSelectedFile();
        java.io.File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")
            ? chosen : new java.io.File(chosen.getAbsolutePath() + ".pdf");
        try { PdfExportService.laporan(file, laporanDitampilkan); JOptionPane.showMessageDialog(this, "Laporan PDF berhasil dibuat."); }
        catch (java.io.IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor PDF gagal: " + ex.getMessage(), "Ekspor gagal", JOptionPane.ERROR_MESSAGE); }
    }

    private void exportExcel(MainFrame frame) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File chosen = chooser.getSelectedFile();
        java.io.File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx")
            ? chosen : new java.io.File(chosen.getAbsolutePath() + ".xlsx");
        try {
            new ExcelService().eksporLaporan(file, laporanDitampilkan);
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
