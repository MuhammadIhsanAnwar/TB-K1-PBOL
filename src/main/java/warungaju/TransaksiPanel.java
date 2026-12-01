package warungaju;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

public class TransaksiPanel extends JPanel {
    final MainFrame f;

    // Tabel dibuat READ-ONLY. Sebelumnya sel bisa diedit langsung (klik dua kali),
    // dan itu hanya mengubah isi tabel di layar, bukan f.transaksi, sehingga
    // tidak pernah sampai ke Supabase.
    final DefaultTableModel model = new DefaultTableModel(
        new String[]{"Tanggal", "Jenis", "Kategori", "Nominal", "Keterangan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table;
    private final JTextField search = UI.input("");
    private final FilterPeriodePanel filterPeriode;

    public TransaksiPanel(MainFrame f) {
        this.f = f;
        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));

        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(18, 0));
        heading.setOpaque(false);
        heading.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Transaksi</h1>"
            + "<font color='#C8D0FF'>Catat dan kelola arus uang usaha</font></html>"),
            BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton add = UI.button("Tambah Transaksi");
        JButton edit = UI.secondaryButton("Ubah");
        JButton delete = UI.secondaryButton("Hapus");
        JButton template = UI.secondaryButton("Unduh Template Excel");
        JButton imp = UI.secondaryButton("Impor Excel");
        JButton exportExcel = UI.secondaryButton("Ekspor Excel");
        JButton exportPdf = UI.secondaryButton("Ekspor PDF");
        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        actions.add(template);
        actions.add(imp);
        actions.add(exportExcel);
        actions.add(exportPdf);

        heading.add(UI.searchBar(search, "Cari kategori atau keterangan"), BorderLayout.EAST);
        top.add(heading, BorderLayout.NORTH);

        for (Transaksi t : f.transaksi) row(t);

        List<LocalDate> dates = new ArrayList<>();
        for (Transaksi t : f.transaksi) dates.add(t.getTanggal());
        filterPeriode = new FilterPeriodePanel(dates, () -> applyFilter(search.getText()));

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.add(filterPeriode);
        controls.add(actions);
        top.add(controls, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UI.styleTable(table);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            void filter() { applyFilter(search.getText()); }
        });

        add(UI.paginatedTable(table), BorderLayout.CENTER);
        add.addActionListener(e -> dialog(null, -1));
        edit.addActionListener(e -> editSelected());
        delete.addActionListener(e -> deleteSelected());
        template.addActionListener(e -> download());
        imp.addActionListener(e -> importExcel());
        exportExcel.addActionListener(e -> export(false));
        exportPdf.addActionListener(e -> export(true));
    }

    private void applyFilter(String text) {
        final String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty() && filterPeriode.semuaDipilih()) {
            UI.setTableFilter(table, null);
            return;
        }
        UI.setTableFilter(table, new RowFilter<TableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                Object tanggal = entry.getValue(0);
                if (!(tanggal instanceof LocalDate)
                    || !filterPeriode.cocok((LocalDate) tanggal)) return false;
                if (query.isEmpty()) return true;
                for (int column : new int[]{1, 2, 4}) {
                    if (String.valueOf(entry.getValue(column)).toLowerCase(Locale.ROOT)
                        .contains(query)) return true;
                }
                return false;
            }
        });
    }

    private Object[] rowData(Transaksi t) {
        return new Object[]{t.getTanggal(), t.getJenis(), t.getKategori(), UI.money(t.getNominal()), t.getKeterangan()};
    }

    private void row(Transaksi t) {
        model.addRow(rowData(t));
    }

    /**
     * Mengembalikan indeks di f.transaksi untuk baris yang dipilih, atau -1.
     * Tabel punya sorter/filter, jadi indeks tampilan HARUS diubah ke indeks model.
     * Urutan baris model sama dengan urutan f.transaksi.
     */
    private int selectedIndex() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih satu baris transaksi dulu.",
                "Belum ada yang dipilih", JOptionPane.INFORMATION_MESSAGE);
            return -1;
        }
        int index = table.convertRowIndexToModel(viewRow);
        if (index < 0 || index >= f.transaksi.size()) return -1;
        return index;
    }

    private void editSelected() {
        int index = selectedIndex();
        if (index < 0) return;
        Transaksi t = f.transaksi.get(index);
        Object produk = t.getProduk();
        if (produk != null && !produk.toString().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Transaksi hasil impor Excel berisi data produk dan HPP, jadi tidak bisa diubah di sini.\n"
                    + "Hapus baris ini lalu tambahkan transaksi baru.",
                "Tidak bisa diubah", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        dialog(t, index);
    }

    private void deleteSelected() {
        int index = selectedIndex();
        if (index < 0) return;
        Transaksi t = f.transaksi.get(index);
        int ok = JOptionPane.showConfirmDialog(this,
            "Hapus transaksi ini?\n" + t.getKategori() + "  -  " + UI.money(t.getNominal())
                + "\n" + t.getKeterangan(),
            "Konfirmasi hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;

        kembalikanStokJikaPenjualanImpor(t);
        f.transaksi.remove(index);   // 1) data utama
        model.removeRow(index);      // 2) tampilan
        f.persistWorkspace(() ->     // 3) kirim ke Supabase
            JOptionPane.showMessageDialog(this, "Transaksi dihapus dan disinkronkan."));
    }

    /** existing == null berarti tambah baru; selain itu ubah data pada indeks tertentu. */
    private void dialog(Transaksi existing, int index) {
        boolean edit = existing != null;

        java.util.List<String> cats = new ArrayList<>(Arrays.asList("Penjualan", "Bahan baku", "Operasional", "Lainnya"));
        if (edit && existing.getKategori() != null && !cats.contains(existing.getKategori())) {
            cats.add(existing.getKategori());
        }

        JTextField nominal = new JTextField(edit ? plain(existing.getNominal()) : "");
        JTextField ket = new JTextField(edit && existing.getKeterangan() != null ? existing.getKeterangan() : "");
        JComboBox<String> jenis = new JComboBox<>(new String[]{"Pemasukan", "Pengeluaran"});
        JComboBox<String> kat = new JComboBox<>(cats.toArray(new String[0]));
        JComboBox<String> produk = new JComboBox<>();
        produk.addItem("-- tidak terkait produk --");
        for (Produk item : f.produk) produk.addItem(item.getNama());
        if (edit) {
            jenis.setSelectedItem(existing.getJenis());
            kat.setSelectedItem(existing.getKategori());
        }

        JPanel p = UI.formGrid();
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.anchor = GridBagConstraints.WEST;
        UI.field(p, g, "Jenis", jenis, 0);
        UI.field(p, g, "Kategori", kat, 1);
        UI.field(p, g, "Produk (untuk penjualan)", produk, 2);
        JTextField jumlah = new JTextField("");
        UI.field(p, g, "Jumlah unit", jumlah, 3);
        UI.field(p, g, "Nominal (otomatis bila pilih produk)", nominal, 4);
        UI.field(p, g, "Keterangan", ket, 5);

        // Nominal ikut terisi otomatis saat produk/jumlah dipilih untuk penjualan,
        // sehingga nilainya terlihat sebelum disimpan.
        final Runnable isiNominal = () -> {
            String nama = String.valueOf(produk.getSelectedItem());
            boolean jual = "Pemasukan".equals(jenis.getSelectedItem())
                && "Penjualan".equals(kat.getSelectedItem()) && !nama.startsWith("--");
            if (!jual) {
                nominal.setEditable(true);
                return;
            }
            Produk dipilih = findProduk(nama);
            if (dipilih == null) return;
            int unit;
            try {
                unit = Integer.parseInt(jumlah.getText().trim());
            } catch (NumberFormatException ex) {
                unit = 0;
            }
            if (unit > 0) {
                nominal.setText(plain(dipilih.getHargaJual() * unit));
                nominal.setEditable(false);
            }
        };
        produk.addActionListener(e -> isiNominal.run());
        jumlah.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { isiNominal.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { isiNominal.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { isiNominal.run(); }
        });
        isiNominal.run();

        int ok = JOptionPane.showConfirmDialog(this, p, edit ? "Ubah transaksi" : "Tambah transaksi",
            JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) return;

        try {
            LocalDate tanggal = edit ? existing.getTanggal() : LocalDate.now();
            String productName = String.valueOf(produk.getSelectedItem());
            boolean saleProduct = "Pemasukan".equals(jenis.getSelectedItem())
                && "Penjualan".equals(kat.getSelectedItem()) && !productName.startsWith("--");
            double value;
            Transaksi t;
            if (saleProduct) {
                int quantity = Integer.parseInt(jumlah.getText().trim());
                Produk selected = findProduk(productName);
                if (quantity <= 0 || selected == null || selected.getStok() < quantity) {
                    throw new ValidasiException(selected == null ? "Produk tidak ditemukan." : "Stok produk tidak mencukupi.");
                }
                value = selected.getHargaJual() * quantity;
                t = new Transaksi(tanggal, "Pemasukan", "Penjualan", value,
                    selected.getHpp() * quantity, ket.getText(), selected.getNama(), quantity);
            } else {
                value = parseNominal(nominal.getText());
                if (value <= 0) throw new ValidasiException("Nominal harus lebih dari 0.");
                t = new Transaksi(tanggal, (String) jenis.getSelectedItem(),
                    (String) kat.getSelectedItem(), value, ket.getText());
            }

            if (edit) {
                f.transaksi.set(index, t);                       // 1) data utama
                Object[] data = rowData(t);                      // 2) tampilan
                for (int c = 0; c < data.length; c++) model.setValueAt(data[c], index, c);
            } else {
                if (saleProduct) kurangiStokUntukPenjualanImpor(t);
                f.transaksi.add(t);
                row(t);
            }
            f.persistWorkspace(() ->                             // 3) kirim ke Supabase
                JOptionPane.showMessageDialog(this, edit
                    ? "Transaksi berhasil diubah dan disinkronkan."
                    : "Transaksi berhasil disimpan dan disinkronkan."));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Nominal harus berupa angka.", "Validasi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private Produk findProduk(String name) {
        for (Produk item : f.produk) if (item.getNama().equalsIgnoreCase(name)) return item;
        return null;
    }

    private void export(boolean pdf) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File raw = chooser.getSelectedFile();
        File file = new File(raw.getAbsolutePath() + (pdf ? ".pdf" : ".xlsx"));
        java.util.List<Object[]> rows = new ArrayList<>();
        for (Transaksi item : f.transaksi) rows.add(new Object[]{item.getTanggal(), item.getJenis(), item.getKategori(), item.getNominal(), item.getHpp(), item.getProduk(), item.getJumlahProduk(), item.getKeterangan()});
        try {
            String[] headers = {"Tanggal", "Jenis", "Kategori", "Nominal", "HPP", "Produk", "Jumlah", "Keterangan"};
            if (pdf) DataExportService.pdf(file, "Transaksi", headers, rows); else DataExportService.excel(file, "Transaksi", headers, rows);
            JOptionPane.showMessageDialog(this, "Data transaksi berhasil diekspor.");
        } catch (IOException ex) { JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(), "Ekspor", JOptionPane.ERROR_MESSAGE); }
    }

    /** Menerima "125000", "125.000", atau "Rp 125.000". Titik dianggap pemisah ribuan. */
    private static double parseNominal(String text) {
        String s = text.trim().replace("Rp", "").replace("rp", "").replace(" ", "")
            .replace(".", "").replace(",", ".");
        return Double.parseDouble(s);
    }

    /** 125000.0 -> "125000" (tanpa ".0" dan tanpa notasi ilmiah). */
    private static String plain(Number n) {
        return new BigDecimal(String.valueOf(n)).stripTrailingZeros().toPlainString();
    }

    private void download() {
        JFileChooser c = new JFileChooser();
        if (c.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                new ExcelService().buatTemplate(new File(c.getSelectedFile().getAbsolutePath() + ".xlsx"));
                JOptionPane.showMessageDialog(this, "Template berhasil dibuat.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void importExcel() {
        JFileChooser c = new JFileChooser();
        if (c.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String path = c.getSelectedFile().getCanonicalPath();
                if (f.importedFiles.contains(path)) {
                    JOptionPane.showMessageDialog(this, "File ini sudah pernah diimpor.", "Duplikasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                java.util.Set<String> names = new java.util.HashSet<>();
                for (Produk p : f.produk) names.add(p.getNama());
                java.util.List<Transaksi> imported = new ExcelService().impor(c.getSelectedFile(), names);

                DefaultTableModel preview = new DefaultTableModel(new String[]{"Tanggal", "Produk", "Penjualan", "HPP", "Keterangan"}, 0);
                for (Transaksi t : imported) preview.addRow(new Object[]{t.getTanggal(), t.getProduk(), UI.money(t.getNominal()), UI.money(t.getHpp()), t.getKeterangan()});

                JTable previewTable = new JTable(preview);
                UI.styleTable(previewTable);
                previewTable.setPreferredScrollableViewportSize(new Dimension(620, 160));

                int ok = JOptionPane.showConfirmDialog(this, new JScrollPane(previewTable), "Preview data aktual (" + imported.size() + " baris)", JOptionPane.OK_CANCEL_OPTION);
                if (ok == JOptionPane.OK_OPTION) {
                    periksaKecukupanStok(imported);
                    for (Transaksi t : imported) {
                        kurangiStokUntukPenjualanImpor(t);
                        f.transaksi.add(t);
                        row(t);
                    }
                    f.importedFiles.add(path);
                    f.actualDataImported = true;
                    f.persistWorkspace(() -> {
                        JOptionPane.showMessageDialog(this, "Data aktual berhasil diimpor dan disinkronkan.");
                    });
                }
            } catch (IOException | RuntimeException ex) {
                JOptionPane.showMessageDialog(this, "Impor gagal: " + ex.getMessage(), "Validasi Excel", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Validasi seluruh file sebelum stok mana pun diubah. */
    private void periksaKecukupanStok(java.util.List<Transaksi> imported) {
        java.util.Map<String, Integer> quantities = new java.util.HashMap<>();
        for (Transaksi transaction : imported) {
            String key = transaction.getProduk().trim().toLowerCase(java.util.Locale.ROOT);
            quantities.put(key, quantities.containsKey(key) ? quantities.get(key)
                + transaction.getJumlahProduk() : transaction.getJumlahProduk());
        }
        for (Produk product : f.produk) {
            Integer requested = quantities.get(product.getNama().trim().toLowerCase(java.util.Locale.ROOT));
            if (requested != null && requested > product.getStok()) {
                throw new ValidasiException("Stok " + product.getNama() + " tidak cukup untuk impor: "
                    + "tersedia " + product.getStok() + ", diminta " + requested + ".");
            }
        }
    }

    private void kurangiStokUntukPenjualanImpor(Transaksi transaction) {
        if (transaction.getJumlahProduk() <= 0) return;
        for (Produk product : f.produk) {
            if (product.getNama().equalsIgnoreCase(transaction.getProduk())) {
                product.kurangiStok(transaction.getJumlahProduk());
                return;
            }
        }
        throw new ValidasiException("Produk " + transaction.getProduk() + " tidak ditemukan.");
    }

    private void kembalikanStokJikaPenjualanImpor(Transaksi transaction) {
        if (transaction.getJumlahProduk() <= 0 || transaction.getProduk().isEmpty()) return;
        for (Produk product : f.produk) {
            if (product.getNama().equalsIgnoreCase(transaction.getProduk())) {
                product.tambahStok(transaction.getJumlahProduk());
                return;
            }
        }
    }
}
