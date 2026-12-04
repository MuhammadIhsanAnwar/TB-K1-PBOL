package warungaju;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.*;

public class DashboardPanel extends JPanel {
    public DashboardPanel(MainFrame f) {
        setLayout(new BorderLayout(0, 22));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        
        JLabel header = UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Ringkasan usaha</h1><font color='#C8D0FF'>Pantau pemasukan, pengeluaran, dan posisi kas.</font></html>");
        header.setFont(new Font(UI.FONT, Font.PLAIN, 14));
        add(header, BorderLayout.NORTH);
        
        double in = f.laporan.pemasukan();
        double out = f.laporan.pengeluaran();
        WorkspaceData.CashFlowSettings cashFlow = f.workspace.cashFlow;
        // Kartu memakai hasil hitung terakhir di halaman Prediksi Arus Kas,
        // supaya angka di sini sama persis dengan saldo akhir di sana.
        int bulanPrediksi = cashFlow.forecastMonths > 0 ? cashFlow.forecastMonths : 3;
        boolean sudahDihitung = cashFlow.forecastMonths > 0;
        double saldoProyeksi = sudahDihitung
            ? cashFlow.forecastResult
            : (cashFlow.startingBalance
                + bulanPrediksi * (cashFlow.monthlyIncome - cashFlow.monthlyExpenses));
        
        JPanel cards = new JPanel(new GridLayout(1, 4, 18, 0));
        cards.setOpaque(false);
        cards.add(UI.card("Pemasukan tercatat", UI.money(in), UI.GREEN, () -> f.showPage("Transaksi")));
        cards.add(UI.card("Pengeluaran tercatat", UI.money(out), UI.RED, () -> f.showPage("Pengeluaran")));
        cards.add(UI.card("Selisih pemasukan", UI.money(in - out), UI.AMBER, () -> f.showPage("Simulasi Bisnis")));
        cards.add(UI.card("Prediksi saldo " + bulanPrediksi + " bulan", UI.money(saldoProyeksi),
            UI.ACCENT, () -> f.showPage("Prediksi Arus Kas")));
        
        JPanel center = new JPanel(new BorderLayout(15, 15));
        center.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);

        GrafikKeuanganPanel grafik = new GrafikKeuanganPanel(f.transaksi);
        center.add(grafik, BorderLayout.CENTER);
        
        JPanel info = UI.glassPanel();
        info.setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 26));
        String status = f.actualDataImported ? "<font color='#DFFF00'><b>Sudah diimpor</b></font>" : "<font color='#C8D0FF'>Belum ada impor</font>";
        JPanel activity = new JPanel(new BorderLayout(10, 10));
        activity.setOpaque(false);
        activity.add(UI.htmlLabel("<html><h2 style='color:#FFFFF0'>Aktivitas keuangan</h2><font color='#C8D0FF'>Data tersimpan pada ruang kerja akun ini.</font></html>"), BorderLayout.NORTH);
        String kondisiKas = saldoProyeksi < 0 ? "Perlu perhatian" : "Positif";
        activity.add(UI.htmlLabel("<html><p style='color:#FFFFF0'><b>" + f.transaksi.size()
            + "</b> transaksi tercatat &nbsp; | &nbsp; Data aktual: " + status
            + "</p><p style='color:#FFFFF0'>Proyeksi saldo: <font color='#DFFF00'><b>"
            + kondisiKas + " (" + UI.money(saldoProyeksi) + ")</b></font></p></html>"),
            BorderLayout.CENTER);

        JPanel shortcuts = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        shortcuts.setOpaque(false);
        shortcuts.add(shortcut("Catat transaksi", "Transaksi", f));
        shortcuts.add(shortcut("Kelola produk", "Produk dan HPP", f));
        shortcuts.add(shortcut("Buat simulasi", "Simulasi Bisnis", f));
        JButton excel = UI.secondaryButton("Ekspor Excel");
        JButton pdf = UI.secondaryButton("Ekspor PDF");
        excel.addActionListener(e -> export(false, f, in, out, saldoProyeksi));
        pdf.addActionListener(e -> export(true, f, in, out, saldoProyeksi));
        shortcuts.add(excel); shortcuts.add(pdf);
        activity.add(shortcuts, BorderLayout.SOUTH);
        info.add(activity, BorderLayout.CENTER);
        
        center.add(info, BorderLayout.SOUTH);
        JScrollPane scroll = new JScrollPane(center);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        add(scroll, BorderLayout.CENTER);
    }

    private JButton shortcut(String label, final String page, final MainFrame frame) {
        JButton button = UI.secondaryButton(label);
        button.addActionListener(e -> frame.showPage(page));
        return button;
    }

    private void export(boolean pdf, MainFrame frame, double income, double expense, double forecast) {
        JFileChooser chooser = new JFileChooser(); if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File chosen = chooser.getSelectedFile();
        String ext = pdf ? ".pdf" : ".xlsx";
        File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(ext)
            ? chosen : new File(chosen.getAbsolutePath() + ext);
        java.util.List<Object[]> rows = new ArrayList<>();
        int bulan = frame.workspace.cashFlow.forecastMonths > 0 ? frame.workspace.cashFlow.forecastMonths : 3;
        rows.add(new Object[]{"Pemasukan tercatat", income}); rows.add(new Object[]{"Pengeluaran tercatat", expense});
        rows.add(new Object[]{"Selisih pemasukan", income - expense}); rows.add(new Object[]{"Prediksi saldo " + bulan + " bulan", forecast}); rows.add(new Object[]{"Jumlah transaksi", frame.transaksi.size()});
        try { if (pdf) DataExportService.pdf(file, "Dashboard", new String[]{"Ringkasan", "Nilai"}, rows); else DataExportService.excel(file, "Dashboard", new String[]{"Ringkasan", "Nilai"}, rows); JOptionPane.showMessageDialog(this, "Ringkasan berhasil diekspor."); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(), "Ekspor", JOptionPane.ERROR_MESSAGE); }
    }
}
