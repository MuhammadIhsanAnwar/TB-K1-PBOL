package warungaju;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.*;

public class SimulasiPanel extends JPanel {
    final JLabel result = UI.htmlLabel("<html><h2 style='color:#FFFFF0'>Belum ada simulasi</h2><p style='color:#C8D0FF'>Atur asumsi usaha, lalu hitung perkiraan laba.</p></html>");

    public SimulasiPanel(MainFrame f) {
        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        
        add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Simulasi Bisnis</h1><font color='#C8D0FF'>Ukur dampak biaya, kapasitas, dan harga terhadap laba usaha.</font></html>"), BorderLayout.NORTH);
        
        JPanel form = UI.formGrid();
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(9, 10, 9, 10);
        
        WorkspaceData.SimulationSettings saved = f.workspace.simulation;
        double actualCost = DataUsaha.rataHppUnit(f.produk);
        double actualPrice = DataUsaha.rataHargaJualUnit(f.produk);
        JTextField bahan = UI.input(String.valueOf(actualCost > 0 ? actualCost : saved.ingredientPrice));
        JTextField karyawan = UI.input(String.valueOf(saved.employeeCount));
        JTextField gaji = UI.input(String.valueOf(saved.salaryPerEmployee));
        JTextField jam = UI.input(String.valueOf(saved.operatingHours));
        JTextField target = UI.input(String.valueOf(saved.monthlySalesTarget));
        JTextField harga = UI.input(String.valueOf(actualPrice > 0 ? actualPrice : saved.sellingPrice));
        
        UI.field(form, g, "Harga bahan baku / unit", bahan, 0);
        UI.field(form, g, "Jumlah karyawan", karyawan, 1);
        UI.field(form, g, "Gaji / karyawan", gaji, 2);
        UI.field(form, g, "Jam operasional / bulan", jam, 3);
        UI.field(form, g, "Target penjualan / bulan", target, 4);
        UI.field(form, g, "Harga jual / unit", harga, 5);
        
        JButton run = UI.button("Simulasikan");
        JButton exportExcel = UI.secondaryButton("Ekspor Excel");
        JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        UI.field(form, g, "", run, 6);
        UI.field(form, g, "", exportExcel, 7);
        UI.field(form, g, "", exportPdf, 8);
        
        JPanel box = UI.glassPanel();
        box.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        box.add(UI.htmlLabel("<html><h2 style='color:#FFFFF0'>Asumsi usaha</h2><p style='color:#C8D0FF'>Sesuaikan nilai dengan rencana produksi dan penjualan Anda.</p></html>"), BorderLayout.NORTH);
        box.add(UI.scrollForm(form), BorderLayout.CENTER);
        
        JPanel output = UI.glassPanel();
        output.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        output.add(UI.htmlLabel("<html><h2 style='color:#FFFFF0'>Hasil simulasi</h2></html>"), BorderLayout.NORTH);
        output.add(new JScrollPane(result), BorderLayout.CENTER);
        
        // Vertikal, bukan horizontal: form berisi 9 baris sehingga panel samping
        // membuat isinya terpotong saat tinggi jendela terbatas.
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, box, output);
        split.setResizeWeight(0.55);
        split.setDividerSize(1);
        split.setContinuousLayout(true);
        split.setBackground(UI.BG_DARK);
        split.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        
        add(split, BorderLayout.CENTER);
        
        run.addActionListener(e -> {
            try {
                double hargaBahan = Double.parseDouble(bahan.getText().trim());
                int jumlahKaryawan = Integer.parseInt(karyawan.getText().trim());
                double gajiKaryawan = Double.parseDouble(gaji.getText().trim());
                double jamOperasional = Double.parseDouble(jam.getText().trim());
                double targetPenjualan = Double.parseDouble(target.getText().trim());
                double hargaJual = Double.parseDouble(harga.getText().trim());
                if (Double.isNaN(hargaBahan) || Double.isInfinite(hargaBahan)
                        || Double.isNaN(gajiKaryawan) || Double.isInfinite(gajiKaryawan)
                        || Double.isNaN(jamOperasional) || Double.isInfinite(jamOperasional)
                        || Double.isNaN(targetPenjualan) || Double.isInfinite(targetPenjualan)
                        || Double.isNaN(hargaJual) || Double.isInfinite(hargaJual)) {
                    throw new ValidasiException("Semua variabel harus berupa angka yang valid.");
                }
                if (hargaBahan < 0 || jumlahKaryawan < 0 || gajiKaryawan < 0
                        || jamOperasional < 0 || targetPenjualan < 0 || hargaJual < 0) {
                    throw new ValidasiException("Variabel simulasi tidak boleh bernilai negatif.");
                }
                SimulasiBisnis service = new SimulasiBisnis(hargaBahan, jumlahKaryawan,
                    gajiKaryawan, jamOperasional, targetPenjualan, hargaJual);
                Perhitungan perhitungan = service;
                double labaBersih = perhitungan.hitung();
                SimulasiBisnis.Result r = service.getHasilTerakhir();
                saved.ingredientPrice = hargaBahan;
                saved.employeeCount = jumlahKaryawan;
                saved.salaryPerEmployee = gajiKaryawan;
                saved.operatingHours = jamOperasional;
                saved.monthlySalesTarget = targetPenjualan;
                saved.sellingPrice = hargaJual;
                f.simpanPengaturan();
                result.setText(UI.html("<html><h2 style='color:#DFFF00'>" + perhitungan.label()
                    + ": " + UI.money(labaBersih) + "</h2><p style='color:#FFFFF0'>Pendapatan: "
                    + UI.money(r.pendapatan) + "<br>HPP: " + UI.money(r.hpp)
                    + "<br>Operasional: " + UI.money(r.operasional) + "<br>Margin: "
                    + String.format("%.1f%%", r.margin) + "</p></html>"));
            } catch (ValidasiException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Semua variabel harus berupa angka.", "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });
        exportExcel.addActionListener(e -> export(false, saved));
        exportPdf.addActionListener(e -> export(true, saved));
    }

    private void export(boolean pdf, WorkspaceData.SimulationSettings saved) {
        JFileChooser chooser = new JFileChooser(); if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File chosen = chooser.getSelectedFile();
        String ext = pdf ? ".pdf" : ".xlsx";
        File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(ext)
            ? chosen : new File(chosen.getAbsolutePath() + ext);
        java.util.List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Harga bahan/unit", saved.ingredientPrice}); rows.add(new Object[]{"Jumlah karyawan", saved.employeeCount});
        rows.add(new Object[]{"Gaji/karyawan", saved.salaryPerEmployee}); rows.add(new Object[]{"Jam operasional/bulan", saved.operatingHours});
        rows.add(new Object[]{"Target penjualan/bulan", saved.monthlySalesTarget}); rows.add(new Object[]{"Harga jual/unit", saved.sellingPrice});
        try { if (pdf) DataExportService.pdf(file, "Simulasi Bisnis", new String[]{"Komponen", "Nilai"}, rows); else DataExportService.excel(file, "Simulasi Bisnis", new String[]{"Komponen", "Nilai"}, rows); JOptionPane.showMessageDialog(this, "Simulasi berhasil diekspor."); }
        catch (IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(), "Ekspor", JOptionPane.ERROR_MESSAGE); }
    }
}
