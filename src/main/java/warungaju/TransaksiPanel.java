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
        JTextField jumlah = new JTextField(edit && existing.getJumlahProduk() > 0
            ? String.valueOf(existing.getJumlahProduk()) : "");
        if (edit) {
            jenis.setSelectedItem(existing.getJenis());
            kat.setSelectedItem(existing.getKategori());
            if (!existing.getProduk().isEmpty()) {
                Produk linked = findProduk(existing.getProdukId(), existing.getProduk());
                if (linked != null) {
                    produk.setSelectedItem(linked.getNama());
                }
            }
        }

        JPanel p = UI.formGrid();
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.anchor = GridBagConstraints.WEST;
        UI.field(p, g, "Jenis", jenis, 0);
        UI.field(p, g, "Kategori", kat, 1);
        UI.field(p, g, "Produk (untuk penjualan)", produk, 2);
        UI.field(p, g, "Jumlah unit", jumlah, 3);
        UI.field(p, g, "Nominal (otomatis bila pilih produk)", nominal, 4);
        UI.field(p, g, "Keterangan", ket, 5);

        // Nominal ikut terisi otomatis saat produk/jumlah dipilih untuk penjualan,
        // sehingga nilainya terlihat sebelum disimpan.
        final Runnable isiNominal = () -> {
            String nama = String.valueOf(produk.getSelectedItem());
            boolean jual = "Pemasukan".equals(jenis.getSelectedItem())
                && "Penjualan".equals(kat.getSelectedItem()) && !nama.startsWith("--");
            jumlah.setEnabled(jual);
            if (!jual) {
                nominal.setEditable(true);
                return;
            }
            Produk dipilih = findProduk(null, nama);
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
            } else {
                nominal.setEditable(true);
            }
        };
        jenis.addActionListener(e -> isiNominal.run());
        kat.addActionListener(e -> isiNominal.run());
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
            Produk selected = null;
            if (saleProduct) {
                int quantity;
                try {
                    quantity = Integer.parseInt(jumlah.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new ValidasiException("Jumlah unit harus berupa bilangan bulat positif.");
                }
                selected = findProduk(null, productName);
                if (selected == null) {
                    throw new ValidasiException("Produk tidak ditemukan.");
                }
                if (quantity <= 0) {
                    throw new ValidasiException("Jumlah unit harus lebih dari 0.");
                }
                int stokTersedia = selected.getStok();
                if (edit && existing.getJumlahProduk() > 0 && cocokProduk(selected, existing)) {
                    stokTersedia += existing.getJumlahProduk();
                }
                if (stokTersedia < quantity) {
                    throw new ValidasiException("Stok " + selected.getNama()
                        + " tidak mencukupi (tersedia " + stokTersedia + ", diminta " + quantity + ").");
                }
                value = selected.getHargaJual() * quantity;
                double hppTotal = selected.getHpp() * quantity;
                t = new Transaksi(edit ? existing.getId() : null, tanggal, "Pemasukan",
                    edit ? existing.getKategoriId() : null, "Penjualan", value,
                    hppTotal, ket.getText(), selected.getId(), selected.getNama(), quantity);
            } else {
                value = parseNominal(nominal.getText());
                if (value <= 0) throw new ValidasiException("Nominal harus lebih dari 0.");
                t = new Transaksi(edit ? existing.getId() : null, tanggal,
                    (String) jenis.getSelectedItem(),
                    edit ? existing.getKategoriId() : null,
                    (String) kat.getSelectedItem(), value, 0, ket.getText(), null, "", 0);
            }

            if (edit) {
                kembalikanStokJikaPenjualanImpor(existing);
                if (saleProduct) kurangiStokUntukPenjualanImpor(t);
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
        } catch (ValidasiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Nominal harus berupa angka.", "Validasi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private boolean cocokProduk(Produk p, Transaksi t) {
        if (p == null || t == null) return false;
        if (t.getProdukId() != null && !t.getProdukId().isEmpty()) {
            return p.getId().equals(t.getProdukId());
        }
        return !t.getProduk().isEmpty() && p.getNama().equalsIgnoreCase(t.getProduk());
    }

    private Produk findProduk(String id, String name) {
        if (id != null && !id.trim().isEmpty()) {
            for (Produk item : f.produk) {
                if (id.trim().equals(item.getId())) return item;
            }
        }
        if (name != null && !name.trim().isEmpty()) {
            for (Produk item : f.produk) {
                if (item.getNama().equalsIgnoreCase(name.trim())) return item;
            }
        }
        return null;
    }

    private void export(boolean pdf) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File raw = chooser.getSelectedFile();
        String ext = pdf ? ".pdf" : ".xlsx";
        File file = raw.getName().toLowerCase(Locale.ROOT).endsWith(ext)
            ? raw : new File(raw.getAbsolutePath() + ext);

        List<Transaksi> filtered = transaksiSesuaiFilter();
        try {
            if (pdf) {
                PdfExportService.transaksi(file, filtered, filterPeriode.deskripsiPeriode());
            } else {
                List<Object[]> rows = new ArrayList<>();
                for (Transaksi item : filtered) {
                    rows.add(new Object[]{
                        item.getTanggal(), item.getJenis(), item.getKategori(),
                        item.getNominal(), item.getHpp(), item.getProduk(),
                        item.getJumlahProduk(), item.getKeterangan()
                    });
                }
                String[] headers = {"Tanggal", "Jenis", "Kategori", "Nominal", "HPP", "Produk", "Jumlah", "Keterangan"};
                DataExportService.excel(file, "Transaksi", headers, rows);
            }
            JOptionPane.showMessageDialog(this, "Data transaksi berhasil diekspor.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ekspor gagal: " + ex.getMessage(),
                "Ekspor", JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<Transaksi> transaksiSesuaiFilter() {
        String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        List<Transaksi> result = new ArrayList<>();
        for (Transaksi item : f.transaksi) {
            if (!filterPeriode.cocok(item.getTanggal())) continue;
            if (!query.isEmpty()) {
                boolean match = item.getJenis().toLowerCase(Locale.ROOT).contains(query)
                    || item.getKategori().toLowerCase(Locale.ROOT).contains(query)
                    || item.getKeterangan().toLowerCase(Locale.ROOT).contains(query);
                if (!match) continue;
            }
            result.add(item);
        }
        return result;
    }

    /** Menerima "125000", "125.000", "125.000,50", atau "Rp 125.000". */
    static double parseNominal(String text) {
        String s = text == null ? "" : text.trim()
            .replace("Rp", "").replace("rp", "").replace(" ", "");
        if (s.isEmpty()) {
            throw new ValidasiException("Nominal tidak boleh kosong.");
        }
        if (s.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            s = s.replace(".", "");
        } else if (s.contains(".") && s.contains(",")) {
            s = s.replace(".", "").replace(",", ".");
        } else if (s.contains(",")) {
            s = s.replace(",", ".");
        }
        double value = Double.parseDouble(s);
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new ValidasiException("Nominal harus berupa angka yang valid.");
        }
        return value;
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
                        Produk matched = findProduk(null, t.getProduk());
                        Transaksi linked = matched != null
                            ? t.withProdukRef(matched.getId(), matched.getNama()) : t;
                        kurangiStokUntukPenjualanImpor(linked);
                        f.transaksi.add(linked);
                        row(linked);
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
            if (!key.isEmpty() && findProduk(null, transaction.getProduk()) == null) {
                throw new ValidasiException("Produk \"" + transaction.getProduk()
                    + "\" belum terdaftar di menu Produk dan HPP.");
            }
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
        Produk product = findProduk(transaction.getProdukId(), transaction.getProduk());
        if (product == null) {
            throw new ValidasiException("Produk " + transaction.getProduk() + " tidak ditemukan.");
        }
        product.kurangiStok(transaction.getJumlahProduk());
    }

    private void kembalikanStokJikaPenjualanImpor(Transaksi transaction) {
        if (transaction.getJumlahProduk() <= 0
                && (transaction.getProdukId() == null || transaction.getProdukId().isEmpty())
                && transaction.getProduk().isEmpty()) {
            return;
        }
        if (transaction.getJumlahProduk() <= 0) return;
        Produk product = findProduk(transaction.getProdukId(), transaction.getProduk());
        if (product != null) {
            product.tambahStok(transaction.getJumlahProduk());
        }
    }
}
