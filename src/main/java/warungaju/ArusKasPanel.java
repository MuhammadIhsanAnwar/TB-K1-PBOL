package warungaju;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ArusKasPanel extends JPanel {
    public ArusKasPanel(MainFrame f) {
        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        
        add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Prediksi Arus Kas</h1><font color='#C8D0FF'>Perkirakan posisi kas dari asumsi pemasukan dan pengeluaran.</font></html>"), BorderLayout.NORTH);
        
        JPanel input = UI.glassPanel();
        input.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        
        WorkspaceData.CashFlowSettings saved = f.workspace.cashFlow;
        // Kembalikan isian terakhir yang tersimpan; akun baru mulai dari 0.
        JTextField saldo = UI.input(String.valueOf(saved.startingBalance));
        JTextField in = UI.input(String.valueOf(saved.monthlyIncome));
        JTextField out = UI.input(String.valueOf(saved.monthlyExpenses));
        JComboBox<Integer> durasi = new JComboBox<>(new Integer[]{3, 6, 12});
        durasi.setSelectedItem(saved.forecastMonths > 0 ? saved.forecastMonths : 6);
        durasi.setPreferredSize(new Dimension(180, 42));
        JButton run = UI.button("Hitung Prediksi");
        JButton exportExcel = UI.secondaryButton("Ekspor Excel");
        JButton exportPdf = UI.secondaryButton("Ekspor PDF");

        input.setLayout(new GridBagLayout());
        GridBagConstraints fields = new GridBagConstraints();
        UI.field(input, fields, "Saldo awal", saldo, 0);
        UI.field(input, fields, "Pemasukan / bulan (rata-rata data)", in, 1);
        UI.field(input, fields, "Pengeluaran / bulan (rata-rata data)", out, 2);
        UI.field(input, fields, "Lama prediksi (bulan)", durasi, 3);
        fields.gridx = 1;
        fields.gridy = 4;
        fields.weightx = 1;
        fields.fill = GridBagConstraints.HORIZONTAL;
        fields.insets = new Insets(10, 0, 0, 10);
        input.add(run, fields);
        fields.gridy = 5; input.add(exportExcel, fields);
        fields.gridy = 6; input.add(exportPdf, fields);
        
        DefaultTableModel m = new DefaultTableModel(new String[]{"Periode", "Prediksi Pemasukan", "Prediksi Pengeluaran", "Saldo Akhir", "Status"}, 0);
        JTable table = new JTable(m);
        UI.styleTable(table);
        
        JLabel saldoAkhir = new JLabel("Saldo akhir: -");
        saldoAkhir.setForeground(UI.TEXT_LIGHT);
        saldoAkhir.setFont(new Font(UI.FONT, Font.BOLD, 16));
        saldoAkhir.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));

        // Tinggi tabel ditetapkan langsung, bukan diserahkan ke BorderLayout.CENTER.
        // BorderLayout.CENTER bisa menyusut hampir nol saat jendela tinggi,
        // sehingga tabel tampak tenggelam di bawah panel input.
        JPanel tabelPanel = UI.paginatedTable(table);
        tabelPanel.setPreferredSize(new Dimension(900, 170));
        tabelPanel.setMinimumSize(new Dimension(400, 120));

        JPanel inputDanTabel = new JPanel(new BorderLayout(0, 12));
        inputDanTabel.setOpaque(false);
        inputDanTabel.add(input, BorderLayout.NORTH);
        inputDanTabel.add(tabelPanel, BorderLayout.CENTER);

        JScrollPane gulir = new JScrollPane(inputDanTabel);
        gulir.setBorder(BorderFactory.createEmptyBorder());
        gulir.setOpaque(false);
        gulir.getViewport().setOpaque(false);
        gulir.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        gulir.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        gulir.getVerticalScrollBar().setUnitIncrement(22);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(gulir, BorderLayout.CENTER);
        body.add(saldoAkhir, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);
        
        run.addActionListener(e -> {
            m.setRowCount(0);
            try {
                double saldoAwal = Double.parseDouble(saldo.getText().trim());
                double pemasukan = Double.parseDouble(in.getText().trim());
                double pengeluaran = Double.parseDouble(out.getText().trim());
                int bulan = (Integer) durasi.getSelectedItem();
                if (saldoAwal <= 0 && pemasukan <= 0 && pengeluaran <= 0) {
                    JOptionPane.showMessageDialog(this,
                        "Isi minimal satu nilai lebih dari 0. Saldo awal, pemasukan, dan pengeluaran tidak boleh semuanya 0.",
                        "Data belum diisi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (pemasukan < 0 || pengeluaran < 0 || saldoAwal < 0) {
                    JOptionPane.showMessageDialog(this, "Nilai tidak boleh negatif.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                saved.startingBalance = saldoAwal;
                saved.monthlyIncome = pemasukan;
                saved.monthlyExpenses = pengeluaran;
                saved.forecastMonths = bulan;
                PrediksiArusKas service = new PrediksiArusKas(saved.startingBalance,
                    saved.monthlyIncome, saved.monthlyExpenses, bulan);
                Perhitungan perhitungan = service;
                double nilaiAkhir = perhitungan.hitung();
                for (PrediksiArusKas.Month x : service.prediksi()) {
                    m.addRow(new Object[]{x.nama, UI.money(x.pemasukan), UI.money(x.pengeluaran), UI.money(x.saldo), x.saldo < 0 ? "DEFISIT" : "Aman"});
                }
                saldoAkhir.setText(perhitungan.label() + " " + bulan + " bulan: " + UI.money(nilaiAkhir));
                saved.forecastResult = nilaiAkhir;
                f.simpanPengaturan();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Input harus angka.", "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });
        exportExcel.addActionListener(e -> export(false, m));
        exportPdf.addActionListener(e -> export(true, m));
    }

    private void export(boolean pdf, DefaultTableModel model) {
        JFileChooser chooser = new JFileChooser(); if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File chosen = chooser.getSelectedFile();
        String ext = pdf ? ".pdf" : ".xlsx";
        File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(ext)
            ? chosen : new File(chosen.getAbsolutePath() + ext);
        java.util.List<Object[]> rows = new ArrayList<>();
        for (int r = 0; r < model.getRowCount(); r++) { Object[] row = new Object[model.getColumnCount()]; for (int c = 0; c < row.length; c++) row[c] = model.getValueAt(r, c); rows.add(row); }
        try { String[] headers = {"Periode", "Prediksi Pemasukan", "Prediksi Pengeluaran", "Saldo Akhir", "Status"}; if (pdf) DataExportService.pdf(file, "Prediksi Arus Kas", headers, rows); else DataExportService.excel(file, "Prediksi Arus Kas", headers, rows); JOptionPane.showMessageDialog(this, "Prediksi arus kas berhasil diekspor."); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(), "Ekspor", JOptionPane.ERROR_MESSAGE); }
    }
}
