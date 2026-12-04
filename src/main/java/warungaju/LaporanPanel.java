package warungaju;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class LaporanPanel extends JPanel {
    private static final String[] NAMA_BULAN = {
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private final MainFrame frame;
    private final JTabbedPane tabs = new JTabbedPane();
    private final FilterPeriodePanel filterPeriode;
    private final JPanel ringkasanKas = new JPanel(new GridLayout(1, 4, 14, 0));
    private final JLabel catatanModalLabel = new JLabel(" ");
    private List<Laporan> laporanDitampilkan = new ArrayList<>();

    public LaporanPanel(MainFrame f) {
        this.frame = f;
        setLayout(new BorderLayout(18, 16));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));

        List<LocalDate> dates = new ArrayList<>();
        for (Transaksi transaksi : f.transaksi) dates.add(transaksi.getTanggal());
        for (ModalBulanan modal : f.modalBulanan) {
            dates.add(LocalDate.of(modal.getTahun(), modal.getBulan(), 1));
        }
        filterPeriode = new FilterPeriodePanel(dates, this::tampilkanLaporan);

        tabs.setBackground(UI.BG_DARK);
        tabs.setForeground(UI.TEXT_LIGHT);
        tabs.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.setOpaque(false);
        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        titleRow.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Laporan Keuangan</h1>"
            + "<font color='#C8D0FF'>Ringkasan laba rugi, arus kas, modal awal, dan posisi keuangan usaha</font></html>"),
            BorderLayout.CENTER);
        JButton btnModalAwal = UI.button("Input Modal Awal Bulan");
        btnModalAwal.addActionListener(event -> bukaDialogModalAwal());
        JPanel topButtonWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        topButtonWrap.setOpaque(false);
        topButtonWrap.add(btnModalAwal);
        titleRow.add(topButtonWrap, BorderLayout.EAST);
        header.add(titleRow, BorderLayout.NORTH);

        JPanel filterAndSummary = new JPanel();
        filterAndSummary.setOpaque(false);
        filterAndSummary.setLayout(new BoxLayout(filterAndSummary, BoxLayout.Y_AXIS));
        filterPeriode.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterAndSummary.add(filterPeriode);
        filterAndSummary.add(Box.createVerticalStrut(10));

        ringkasanKas.setOpaque(false);
        ringkasanKas.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterAndSummary.add(ringkasanKas);
        catatanModalLabel.setForeground(UI.TEXT_MUTED);
        catatanModalLabel.setFont(new Font(UI.FONT, Font.ITALIC, 12));
        catatanModalLabel.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
        catatanModalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterAndSummary.add(catatanModalLabel);

        header.add(filterAndSummary, BorderLayout.CENTER);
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
        double pemasukanPeriode = 0;
        double pengeluaranPeriode = 0;
        for (Transaksi transaksi : frame.transaksi) {
            if (filterPeriode.cocok(transaksi.getTanggal())) {
                transaksiPeriode.add(transaksi);
                if (Transaksi.PEMASUKAN.equals(transaksi.getJenis())) {
                    pemasukanPeriode += transaksi.getNominal();
                } else if (Transaksi.PENGELUARAN.equals(transaksi.getJenis())) {
                    pengeluaranPeriode += transaksi.getNominal();
                }
            }
        }

        double modalAwalPeriode = 0;
        List<String> catatanList = new ArrayList<>();
        for (ModalBulanan modal : frame.modalBulanan) {
            if (filterPeriode.cocokPeriode(modal.getTahun(), modal.getBulan())) {
                modalAwalPeriode += modal.getNominal();
                if (!modal.getKeterangan().isEmpty()) {
                    catatanList.add(NAMA_BULAN[modal.getBulan() - 1] + " " + modal.getTahun()
                        + ": " + modal.getKeterangan());
                }
            }
        }
        double saldoKasPeriode = ModalBulanan.hitungSaldoKas(
            modalAwalPeriode, pemasukanPeriode, pengeluaranPeriode);

        ringkasanKas.removeAll();
        String labelPeriode = filterPeriode.deskripsiPeriode();
        ringkasanKas.add(UI.card("Modal Awal (" + labelPeriode + ")",
            UI.money(modalAwalPeriode), UI.PURPLE_TEXT));
        ringkasanKas.add(UI.card("Pemasukan Transaksi",
            UI.money(pemasukanPeriode), UI.GREEN));
        ringkasanKas.add(UI.card("Total Pengeluaran",
            UI.money(pengeluaranPeriode), UI.RED));
        ringkasanKas.add(UI.card("Sisa / Saldo Kas",
            UI.money(saldoKasPeriode), saldoKasPeriode < 0 ? UI.RED : UI.ACCENT));
        ringkasanKas.revalidate();
        ringkasanKas.repaint();

        if (catatanList.isEmpty()) {
            catatanModalLabel.setText("Rumus Saldo Kas: (Modal Awal + Pemasukan Transaksi) - Pengeluaran  |  Periode: " + labelPeriode);
        } else {
            String preview = catatanList.size() == 1 ? catatanList.get(0)
                : catatanList.get(0) + " (+" + (catatanList.size() - 1) + " catatan lain)";
            catatanModalLabel.setText("Catatan Modal Awal: " + preview);
        }

        laporanDitampilkan = frame.laporan.semua(transaksiPeriode, modalAwalPeriode);
        tabs.removeAll();
        // Polimorfisme: semua laporan diperlakukan sama lewat tipe Laporan.
        for (Laporan laporan : laporanDitampilkan) {
            tabs.addTab(laporan.judul(), panelLaporan(laporan));
        }
        tabs.revalidate();
        tabs.repaint();
    }

    private void bukaDialogModalAwal() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        final JDialog dialog = new JDialog(owner, "Manajemen Kas - Modal Awal Bulanan",
            Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(680, 520);
        dialog.setMinimumSize(new Dimension(560, 440));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBackground(UI.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JComboBox<String> cbBulan = new JComboBox<>(NAMA_BULAN);
        int bulanAktif = filterPeriode.getSelectedBulan();
        cbBulan.setSelectedIndex(bulanAktif > 0 ? bulanAktif - 1 : LocalDate.now().getMonthValue() - 1);

        int tahunDefault = filterPeriode.getSelectedTahun() != null
            ? filterPeriode.getSelectedTahun() : Year.now().getValue();
        JSpinner spTahun = new JSpinner(new SpinnerNumberModel(tahunDefault, 2000, 2100, 1));
        spTahun.setEditor(new JSpinner.NumberEditor(spTahun, "#"));
        spTahun.setPreferredSize(new Dimension(180, 42));

        JTextField txtNominal = UI.input("");
        JTextField txtKeterangan = UI.input("");

        JPanel form = UI.formGrid();
        GridBagConstraints g = new GridBagConstraints();
        UI.field(form, g, "Bulan", cbBulan, 0);
        UI.field(form, g, "Tahun", spTahun, 1);
        UI.field(form, g, "Nominal Modal Awal (Rp)", txtNominal, 2);
        UI.field(form, g, "Keterangan (opsional)", txtKeterangan, 3);

        JButton btnSimpan = UI.button("Simpan Modal Awal");
        JButton btnHapus = UI.secondaryButton("Hapus Terpilih");
        JButton btnTutup = UI.secondaryButton("Tutup");
        JPanel formActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        formActions.setOpaque(false);
        formActions.add(btnHapus);
        formActions.add(btnSimpan);
        formActions.add(btnTutup);

        DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Periode", "Nominal Modal", "Keterangan"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblModal = new JTable(tableModel);
        tblModal.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UI.styleTable(tblModal);

        final Runnable muatTabel = () -> {
            Collections.sort(frame.modalBulanan, Comparator
                .comparingInt(ModalBulanan::getTahun).reversed()
                .thenComparing(Comparator.comparingInt(ModalBulanan::getBulan).reversed()));
            tableModel.setRowCount(0);
            for (ModalBulanan m : frame.modalBulanan) {
                tableModel.addRow(new Object[]{
                    NAMA_BULAN[m.getBulan() - 1] + " " + m.getTahun(),
                    UI.money(m.getNominal()),
                    m.getKeterangan()
                });
            }
        };
        muatTabel.run();

        final Runnable isiJikaSudahAda = () -> {
            int bln = cbBulan.getSelectedIndex() + 1;
            int thn = ((Number) spTahun.getValue()).intValue();
            for (ModalBulanan m : frame.modalBulanan) {
                if (m.getTahun() == thn && m.getBulan() == bln) {
                    txtNominal.setText(new BigDecimal(String.valueOf(m.getNominal()))
                        .stripTrailingZeros().toPlainString());
                    txtKeterangan.setText(m.getKeterangan());
                    return;
                }
            }
        };
        isiJikaSudahAda.run();

        tblModal.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = tblModal.getSelectedRow();
            if (row >= 0 && row < frame.modalBulanan.size()) {
                ModalBulanan m = frame.modalBulanan.get(row);
                cbBulan.setSelectedIndex(m.getBulan() - 1);
                spTahun.setValue(m.getTahun());
                txtNominal.setText(new BigDecimal(String.valueOf(m.getNominal()))
                    .stripTrailingZeros().toPlainString());
                txtKeterangan.setText(m.getKeterangan());
            }
        });

        btnSimpan.addActionListener(e -> {
            try {
                int bln = cbBulan.getSelectedIndex() + 1;
                int thn = ((Number) spTahun.getValue()).intValue();
                double nom = parseNominalModal(txtNominal.getText());
                String ket = txtKeterangan.getText();

                ModalBulanan existing = null;
                for (ModalBulanan m : frame.modalBulanan) {
                    if (m.getTahun() == thn && m.getBulan() == bln) {
                        existing = m;
                        break;
                    }
                }
                if (existing != null) {
                    existing.setNominal(nom);
                    existing.setKeterangan(ket);
                } else {
                    frame.modalBulanan.add(new ModalBulanan(thn, bln, nom, ket));
                }

                filterPeriode.pastikanTahunAda(thn);
                muatTabel.run();
                tampilkanLaporan();
                frame.simpanPengaturan();
                JOptionPane.showMessageDialog(dialog,
                    "Modal awal " + NAMA_BULAN[bln - 1] + " " + thn
                        + " berhasil dicatat ke Kas.",
                    "Tersimpan", JOptionPane.INFORMATION_MESSAGE);
            } catch (ValidasiException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });

        btnHapus.addActionListener(e -> {
            int row = tblModal.getSelectedRow();
            if (row < 0 || row >= frame.modalBulanan.size()) {
                JOptionPane.showMessageDialog(dialog,
                    "Pilih baris modal awal yang akan dihapus.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            ModalBulanan target = frame.modalBulanan.get(row);
            int ok = JOptionPane.showConfirmDialog(dialog,
                "Hapus modal awal " + NAMA_BULAN[target.getBulan() - 1] + " "
                    + target.getTahun() + " (" + UI.money(target.getNominal()) + ")?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;
            frame.modalBulanan.remove(row);
            muatTabel.run();
            tampilkanLaporan();
            frame.simpanPengaturan();
        });

        btnTutup.addActionListener(e -> dialog.dispose());

        JPanel topWrap = new JPanel(new BorderLayout(0, 10));
        topWrap.setOpaque(false);
        topWrap.add(form, BorderLayout.CENTER);
        topWrap.add(formActions, BorderLayout.SOUTH);

        root.add(topWrap, BorderLayout.NORTH);
        root.add(UI.scrollPane(tblModal), BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private static double parseNominalModal(String text) {
        String bersih = text == null ? "" : text.trim()
            .replace("Rp", "").replace("rp", "").replace(" ", "");
        if (bersih.isEmpty()) {
            throw new ValidasiException("Nominal modal awal tidak boleh kosong.");
        }
        if (bersih.matches("\\d{1,3}(\\.\\d{3})+")) {
            bersih = bersih.replace(".", "");
        } else if (bersih.contains(",") && !bersih.contains(".")) {
            bersih = bersih.replace(",", ".");
        } else if (bersih.contains(".") && bersih.contains(",")) {
            bersih = bersih.replace(".", "").replace(",", ".");
        }
        try {
            double val = Double.parseDouble(bersih);
            if (val < 0) {
                throw new ValidasiException("Nominal modal awal tidak boleh negatif.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new ValidasiException("Nominal modal awal harus berupa angka yang valid.");
        }
    }

    private void exportPdf(MainFrame frame) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File chosen = chooser.getSelectedFile();
        java.io.File file = chosen.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")
            ? chosen : new java.io.File(chosen.getAbsolutePath() + ".pdf");
        try {
            PdfExportService.laporan(file, laporanDitampilkan, filterPeriode.deskripsiPeriode());
            JOptionPane.showMessageDialog(this, "Laporan PDF berhasil dibuat.");
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, "Ekspor PDF gagal: " + ex.getMessage(),
                "Ekspor gagal", JOptionPane.ERROR_MESSAGE);
        }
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
