package warungaju;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class ProdukPanel extends JPanel {

    private final MainFrame f;

    // Tabel tidak boleh diedit langsung; perubahan lewat tombol Edit
    private final DefaultTableModel model = new DefaultTableModel(
        new String[]{"Produk", "Biaya per Unit", "Harga Jual", "Stok", "HPP", "Margin"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);


    public ProdukPanel(MainFrame f) {

        this.f = f;

        setLayout(new BorderLayout(18, 18));
        setBackground(UI.BG_DARK);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));


        // Bagian atas: judul + tombol aksi + kolom pencarian
        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(18, 0));
        heading.setOpaque(false);
        heading.add(UI.htmlLabel("<html><h1 style='color:#FFFFF0'>Produk dan HPP</h1>"
            + "<font color='#C8D0FF'>Kelola produk, biaya, dan margin keuntungan</font></html>"),
            BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(2, 5, 8, 8));
        actions.setOpaque(false);

        JButton btnTambah = UI.button("Tambah Produk");
        JButton btnEdit = UI.secondaryButton("Edit");
        JButton btnRumusHpp = UI.secondaryButton("Rumus HPP");
        JButton btnHapus = UI.secondaryButton("Hapus");
        btnHapus.setToolTipText("Pilih beberapa produk dengan Ctrl/Shift + klik untuk menghapus sekaligus.");
        JButton btnTambahStok = UI.secondaryButton("Tambah Stok");
        JButton btnKurangiStok = UI.secondaryButton("Kurangi Stok");
        JButton btnTemplate = UI.secondaryButton("Template Excel");
        JButton btnImpor = UI.secondaryButton("Impor Produk Excel");
        JButton btnExcel = UI.secondaryButton("Ekspor Excel");
        JButton btnPdf = UI.secondaryButton("Ekspor PDF");

        JTextField txtCari = UI.input("");
        heading.add(UI.searchBar(txtCari, "Cari nama produk"), BorderLayout.EAST);

        actions.add(btnTambah);
        actions.add(btnEdit);
        actions.add(btnRumusHpp);
        actions.add(btnHapus);
        actions.add(btnTambahStok);
        actions.add(btnKurangiStok);
        actions.add(btnTemplate);
        actions.add(btnImpor);
        actions.add(btnExcel);
        actions.add(btnPdf);
        top.add(heading, BorderLayout.NORTH);
        top.add(actions, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);


        // Tabel + pencarian berdasarkan nama produk (kolom 0)
        UI.styleTable(table);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        final TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(model);

        table.setRowSorter(sorter);
        sorter.addRowSorterListener(event -> table.clearSelection());

        txtCari.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) { filter(); }

            @Override
            public void removeUpdate(DocumentEvent e) { filter(); }

            @Override
            public void changedUpdate(DocumentEvent e) { filter(); }

            private void filter() {

                String kata = txtCari.getText().trim();

                if (kata.isEmpty()) {
                    UI.setTableFilter(table, null);
                } else {
                    UI.setTableFilter(table,
                        RowFilter.regexFilter(
                            "(?i)" + java.util.regex.Pattern.quote(kata), 0
                        )
                    );
                }
            }
        });

        add(UI.paginatedTable(table), BorderLayout.CENTER);

        muatUlang();


        // Event handling tombol
        btnTambah.addActionListener(e -> formProduk(null));
        btnEdit.addActionListener(e -> edit());
        btnRumusHpp.addActionListener(e -> aturRumusHpp());
        btnHapus.addActionListener(e -> hapus());
        btnTambahStok.addActionListener(e -> ubahStok(true));
        btnKurangiStok.addActionListener(e -> ubahStok(false));
        btnTemplate.addActionListener(e -> downloadTemplate());
        btnImpor.addActionListener(e -> importExcel());
        btnExcel.addActionListener(e -> export(false));
        btnPdf.addActionListener(e -> export(true));
    }

    private void aturRumusHpp() {
        String currentFormula = f.workspace.hppFormula;
        JTextField fixedAmount = UI.input("2000");
        JTextField percentage = UI.input("10");
        JTextField manualFormula = UI.input(currentFormula);
        JComboBox<String> method = new JComboBox<>(new String[]{
            "Sama dengan Biaya per Unit",
            "Tambah biaya tetap, misalnya biaya kemasan",
            "Tambah persentase dari Biaya per Unit",
            "Atur rumus sendiri (lanjutan)"
        });

        java.util.regex.Matcher fixedFormula = java.util.regex.Pattern
            .compile("(?i)^\\s*biaya\\s*\\+\\s*(\\d+)\\s*$")
            .matcher(currentFormula);
        java.util.regex.Matcher percentageFormula = java.util.regex.Pattern
            .compile("(?i)^\\s*biaya\\s*\\*\\s*\\(\\s*1\\s*\\+\\s*(\\d+(?:\\.\\d+)?)\\s*/\\s*100\\s*\\)\\s*$")
            .matcher(currentFormula);
        if ("biaya".equalsIgnoreCase(currentFormula.trim())) {
            method.setSelectedIndex(0);
        } else if (fixedFormula.matches()) {
            method.setSelectedIndex(1);
            fixedAmount.setText(fixedFormula.group(1));
        } else if (percentageFormula.matches()) {
            method.setSelectedIndex(2);
            percentage.setText(percentageFormula.group(1));
        } else {
            method.setSelectedIndex(3);
        }

        JPanel methodRow = new JPanel(new BorderLayout(12, 0));
        methodRow.setOpaque(false);
        methodRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel methodLabel = new JLabel("Bagaimana HPP dihitung?");
        methodLabel.setForeground(UI.TEXT_LIGHT);
        methodRow.add(methodLabel, BorderLayout.WEST);
        methodRow.add(method, BorderLayout.CENTER);

        JPanel cards = new JPanel(new CardLayout());
        cards.setOpaque(false);
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        cards.add(hppInputCard("Biaya per Unit menjadi HPP tanpa tambahan.",
            "Pilih cara lain jika ada biaya tambahan yang ingin dihitung."),
            "0");
        cards.add(hppInputCard("Tambahan biaya per unit (rupiah)", fixedAmount,
            "Ketik angka saja, tanpa Rp atau pemisah ribuan. Contoh: 2000."),
            "1");
        cards.add(hppInputCard("Persentase tambahan (%)", percentage,
            "Contoh: 10 berarti HPP ditambah 10% dari Biaya per Unit."),
            "2");
        cards.add(hppInputCard("Rumus HPP", manualFormula,
            "Gunakan kata biaya sebagai Biaya per Unit. Contoh: biaya + 2000 "
                + "atau biaya * 1.1. Operator yang tersedia: +, -, *, /, dan tanda kurung."),
            "3");

        JLabel formulaPreview = new JLabel();
        formulaPreview.setForeground(UI.TEXT_MUTED);
        formulaPreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel resultPreview = new JLabel();
        resultPreview.setForeground(UI.GREEN);
        resultPreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel introduction = UI.htmlLabel("<html><b>Atur HPP per unit</b><br>"
            + "Pilih cara hitung yang sesuai. Hasilnya akan diterapkan ke semua produk.</html>");
        introduction.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        content.add(introduction);
        content.add(Box.createVerticalStrut(12));
        content.add(methodRow);
        content.add(Box.createVerticalStrut(8));
        content.add(cards);
        content.add(Box.createVerticalStrut(8));
        content.add(formulaPreview);
        content.add(Box.createVerticalStrut(4));
        content.add(resultPreview);

        Runnable updatePreview = () -> {
            try {
                String formula = formulaForHppMethod(
                    method.getSelectedIndex(), fixedAmount.getText(),
                    percentage.getText(), manualFormula.getText());
                resultPreview.setForeground(UI.GREEN);
                formulaPreview.setText("Rumus yang digunakan: " + formula);
                if (f.produk.isEmpty()) {
                    resultPreview.setText("Pratinjau hasil tersedia setelah ada produk.");
                } else {
                    Produk sample = f.produk.get(0);
                    double hpp = HppFormula.calculateHpp(formula, sample.getBiayaProduksi());
                    resultPreview.setText("Contoh " + sample.getNama() + ": Biaya per Unit "
                        + UI.money(sample.getBiayaProduksi()) + " menghasilkan HPP " + UI.money(hpp));
                }
            } catch (ValidasiException ex) {
                resultPreview.setForeground(UI.RED);
                formulaPreview.setText("Periksa kembali rumus atau angka yang dimasukkan.");
                resultPreview.setText(ex.getMessage());
            }
        };
        method.addActionListener(e -> {
            ((CardLayout) cards.getLayout()).show(cards, String.valueOf(method.getSelectedIndex()));
            updatePreview.run();
        });
        DocumentListener previewListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updatePreview.run(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updatePreview.run(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updatePreview.run(); }
        };
        fixedAmount.getDocument().addDocumentListener(previewListener);
        percentage.getDocument().addDocumentListener(previewListener);
        manualFormula.getDocument().addDocumentListener(previewListener);
        ((CardLayout) cards.getLayout()).show(cards, String.valueOf(method.getSelectedIndex()));
        updatePreview.run();

        int answer = JOptionPane.showConfirmDialog(this,
            content, "Atur Rumus HPP",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;

        try {
            String formula = formulaForHppMethod(
                method.getSelectedIndex(), fixedAmount.getText(),
                percentage.getText(), manualFormula.getText());
            HppFormula.validateForProducts(formula, f.produk);
            for (Produk product : f.produk) product.setHppFormula(formula);
            f.workspace.hppFormula = formula;
            f.persistWorkspace();
            JOptionPane.showMessageDialog(this,
                "Rumus diterapkan pada " + f.produk.size() + " produk.");
        } catch (ValidasiException ex) {
            peringatan(ex.getMessage());
        }
    }

    private JPanel hppInputCard(String label, String help) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setForeground(UI.TEXT_LIGHT);
        panel.add(title, BorderLayout.NORTH);
        panel.add(UI.htmlLabel("<html>" + help + "</html>"), BorderLayout.CENTER);
        return panel;
    }

    private JPanel hppInputCard(String label, JTextField input, String help) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel title = new JLabel(label);
        title.setForeground(UI.TEXT_LIGHT);
        JPanel fieldContent = new JPanel(new BorderLayout(0, 6));
        fieldContent.setOpaque(false);
        fieldContent.add(title, BorderLayout.NORTH);
        fieldContent.add(input, BorderLayout.CENTER);
        fieldContent.add(UI.htmlLabel("<html>" + help + "</html>"), BorderLayout.SOUTH);
        panel.add(fieldContent, BorderLayout.CENTER);
        return panel;
    }

    static String formulaForHppMethod(int method, String fixedAmount,
            String percentage, String manualFormula) {
        switch (method) {
            case 0:
                return "biaya";
            case 1:
                return formulaWithFixedAddition(fixedAmount);
            case 2:
                return formulaWithPercentageAddition(percentage);
            case 3:
                return HppFormula.normalize(manualFormula);
            default:
                throw new ValidasiException("Pilih cara menghitung HPP.");
        }
    }

    static String formulaWithFixedAddition(String input) {
        String value = input == null ? "" : input.trim();
        if (!value.matches("\\d+")) {
            throw new ValidasiException("Tambahan biaya harus berupa angka rupiah, misalnya 2000.");
        }
        return "biaya + " + new BigInteger(value).toString();
    }

    static String formulaWithPercentageAddition(String input) {
        String value = input == null ? "" : input.trim().replace(',', '.');
        if (!value.matches("\\d+(\\.\\d+)?")) {
            throw new ValidasiException("Persentase harus berupa angka, misalnya 10.");
        }
        String normalized = new BigDecimal(value).stripTrailingZeros().toPlainString();
        return "biaya * (1 + " + normalized + " / 100)";
    }


    // ---------- Tabel ----------

    // Isi ulang tabel dari data di MainFrame (urutan baris tabel = urutan list)
    private void muatUlang() {

        model.setRowCount(0);

        for (Produk p : f.produk) {

            model.addRow(new Object[]{
                p.getNama(),
                UI.money(p.getBiayaProduksi()),
                UI.money(p.getHargaJual()),
                p.getStok(),
                UI.money(p.getHpp()),
                String.format("%.1f%%", p.getMargin())
            });
        }
    }


    // Mengambil Produk dari baris yang sedang dipilih di tabel
    private Produk produkDipilih() {

        int baris = table.getSelectedRow();

        if (baris < 0) {
            throw new ValidasiException("Pilih produk di tabel terlebih dahulu.");
        }

        // Baris yang tampak bisa berbeda dari urutan data saat sedang dicari/diurutkan
        int indeks = table.convertRowIndexToModel(baris);

        return f.produk.get(indeks);
    }

    static List<Integer> selectedProductIndices(JTable table, int productCount) {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            throw new ValidasiException("Pilih satu atau beberapa produk di tabel terlebih dahulu.");
        }

        List<Integer> selected = new ArrayList<>();
        for (int viewRow : selectedRows) {
            if (viewRow < 0 || viewRow >= table.getRowCount()) {
                throw new ValidasiException("Pilihan produk sudah tidak valid. Pilih ulang produk.");
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow < 0 || modelRow >= productCount) {
                throw new ValidasiException("Pilihan produk sudah tidak valid. Pilih ulang produk.");
            }
            selected.add(modelRow);
        }
        return selected;
    }


    // ---------- Aksi tombol ----------

    private void edit() {

        try {
            formProduk(produkDipilih());
        } catch (ValidasiException ex) {
            peringatan(ex.getMessage());
        }
    }


    private void hapus() {

        try {
            List<Integer> selected = selectedProductIndices(table, f.produk.size());

            int pilihan = JOptionPane.showConfirmDialog(
                this,
                "Hapus " + selected.size() + " produk yang dipilih?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );

            if (pilihan == JOptionPane.YES_OPTION) {
                Collections.sort(selected, Collections.reverseOrder());
                for (Integer index : selected) f.produk.remove(index.intValue());
                muatUlang();
                f.persistWorkspace();
            }

        } catch (ValidasiException ex) {
            peringatan(ex.getMessage());
        }
    }


    private void ubahStok(boolean tambah) {

        try {

            Produk p = produkDipilih();

            String aksi = tambah ? "ditambahkan" : "dikurangi";

            String input = JOptionPane.showInputDialog(
                this,
                "Jumlah stok yang akan " + aksi + " untuk " + p.getNama() +
                "\n(stok sekarang: " + p.getStok() + ")",
                tambah ? "Tambah Stok" : "Kurangi Stok",
                JOptionPane.QUESTION_MESSAGE
            );

            // Pengguna menekan Cancel
            if (input == null) {
                return;
            }

            int jumlah = parseBulat(input, "Jumlah stok");

            if (tambah) {
                p.tambahStok(jumlah);
            } else {
                p.kurangiStok(jumlah);
            }

            muatUlang();
            f.persistWorkspace();

        } catch (ValidasiException ex) {
            peringatan(ex.getMessage());
        }
    }

    private void downloadTemplate() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile();
        File file = selected.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx") ? selected
            : new File(selected.getAbsolutePath() + ".xlsx");
        try { new ExcelService().buatTemplateProduk(file); JOptionPane.showMessageDialog(this, "Template Produk/HPP berhasil dibuat."); }
        catch (IOException ex) { peringatan("Template gagal dibuat: " + ex.getMessage()); }
    }

    private void importExcel() {
        JFileChooser chooser = ImportFileChooser.create();
        if (ImportFileChooser.showOpenDialog(this, chooser) != JFileChooser.APPROVE_OPTION) return;
        try {
            java.util.List<Produk> imported = new ExcelService().imporProduk(chooser.getSelectedFile());
            for (Produk item : imported) {
                item.setHppFormula(f.workspace.hppFormula);
                periksaDuplikat(item.getNama(), null);
            }
            if (imported.isEmpty()) { peringatan("File tidak memiliki baris produk untuk diimpor."); return; }
            int answer = JOptionPane.showConfirmDialog(this, "Impor " + imported.size()
                + " produk beserta HPP dan stok awal?", "Konfirmasi impor", JOptionPane.OK_CANCEL_OPTION);
            if (answer != JOptionPane.OK_OPTION) return;
            f.produk.addAll(imported);
            muatUlang(); f.persistWorkspace(() -> JOptionPane.showMessageDialog(this, "Produk dan HPP berhasil diimpor dan disimpan."));
        } catch (IOException | ValidasiException ex) { peringatan("Impor Produk/HPP gagal: " + ex.getMessage()); }
    }

    private void export(boolean pdf) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile();
        File file = new File(selected.getAbsolutePath() + (pdf ? ".pdf" : ".xlsx"));
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        for (Produk p : f.produk) rows.add(new Object[]{p.getNama(), p.getBiayaProduksi(), p.getHargaJual(), p.getStok(), p.getHpp(), p.getMargin()});
        try {
            String[] headers = {"Produk", "Biaya per Unit", "Harga Jual", "Stok", "HPP", "Margin (%)"};
            if (pdf) DataExportService.pdf(file, "Produk dan HPP", headers, rows); else DataExportService.excel(file, "Produk dan HPP", headers, rows);
            JOptionPane.showMessageDialog(this, "Data produk berhasil diekspor.");
        } catch (IOException ex) { peringatan("Ekspor gagal: " + ex.getMessage()); }
    }


    // ---------- Form tambah / edit ----------

    // lama == null  -> tambah produk baru
    // lama != null  -> edit produk tersebut
    private void formProduk(Produk lama) {

        // Nilai awal form. Jika validasi gagal, form dibuka lagi
        // dengan isian terakhir agar pengguna tidak mengetik ulang.
        String nama = lama == null ? "" : lama.getNama();
        String biaya = lama == null ? "" : angka(lama.getBiayaProduksi());
        String harga = lama == null ? "" : angka(lama.getHargaJual());
        String stok = lama == null ? "" : String.valueOf(lama.getStok());

        String judul = lama == null ? "Tambah Produk" : "Edit Produk";

        while (true) {

            JTextField txtNama = UI.input(nama);
            JTextField txtBiaya = UI.input(biaya);
            JTextField txtHarga = UI.input(harga);
            JTextField txtStok = UI.input(stok);

            JPanel panel = UI.formGrid();
            GridBagConstraints g = new GridBagConstraints();

            UI.field(panel, g, "Nama produk", txtNama, 0);
            UI.field(panel, g, "Biaya produksi per unit", txtBiaya, 1);
            UI.field(panel, g, "Harga jual / unit", txtHarga, 2);
            UI.field(panel, g, "Stok", txtStok, 3);

            int pilihan = JOptionPane.showConfirmDialog(
                this,
                panel,
                judul,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
            );

            if (pilihan != JOptionPane.OK_OPTION) {
                return;
            }

            nama = txtNama.getText();
            biaya = txtBiaya.getText();
            harga = txtHarga.getText();
            stok = txtStok.getText();

            try {

                simpan(lama, nama, biaya, harga, stok);
                return;

            } catch (ValidasiException ex) {

                peringatan(ex.getMessage());
            }
        }
    }


    private void simpan(Produk lama, String nama, String biaya,
                        String harga, String stok) {

        // 1. Ubah teks menjadi angka (error jika bukan angka)
        double biayaProduksi = parseUang(biaya, "Biaya produksi");
        double hargaJual = parseUang(harga, "Harga jual");
        int stokProduk = parseBulat(stok, "Stok");

        // 2. Buat object sementara: constructor Produk memvalidasi semua nilai.
        //    Jika ada yang salah, ValidasiException dilempar dan data lama tidak berubah.
        Produk baru = new Produk(nama, biayaProduksi, hargaJual, stokProduk);
        baru.setHppFormula(f.workspace.hppFormula);

        // 3. Nama produk tidak boleh kembar
        periksaDuplikat(baru.getNama(), lama);

        // 4. Simpan
        if (lama == null) {

            f.produk.add(baru);

        } else {

            lama.setNama(baru.getNama());
            lama.setBiayaProduksi(baru.getBiayaProduksi());
            lama.setHargaJual(baru.getHargaJual());
            lama.setStok(baru.getStok());
        }

        muatUlang();
        f.persistWorkspace();
    }


    // Nama dibandingkan tanpa membedakan huruf besar/kecil.
    // Produk yang sedang diedit (kecuali) tidak dianggap duplikat dirinya sendiri.
    private void periksaDuplikat(String nama, Produk kecuali) {

        for (Produk p : f.produk) {

            if (p != kecuali && p.getNama().equalsIgnoreCase(nama)) {

                throw new ValidasiException(
                    "Produk \"" + p.getNama() + "\" sudah ada."
                );
            }
        }
    }


    // ---------- Pembantu ----------

    private double parseUang(String teks, String label) {

        String bersih = teks.trim();

        if (bersih.isEmpty()) {
            throw new ValidasiException(label + " tidak boleh kosong.");
        }

        // "9.000" ditulis gaya Indonesia (pemisah ribuan) = sembilan ribu
        if (bersih.matches("\\d{1,3}(\\.\\d{3})+")) {
            bersih = bersih.replace(".", "");
        }

        // Hanya angka (boleh diawali minus dan memakai titik desimal)
        if (!bersih.matches("-?\\d+(\\.\\d+)?")) {
            throw new ValidasiException(
                label + " harus berupa angka (tanpa huruf atau simbol)."
            );
        }

        return Double.parseDouble(bersih);
    }


    private int parseBulat(String teks, String label) {

        String bersih = teks.trim();

        if (bersih.isEmpty()) {
            throw new ValidasiException(label + " tidak boleh kosong.");
        }

        try {

            return Integer.parseInt(bersih);

        } catch (NumberFormatException ex) {

            throw new ValidasiException(
                label + " harus berupa bilangan bulat."
            );
        }
    }


    // Tampilkan angka tanpa ".0" di belakang (9000.0 -> 9000)
    private String angka(double nilai) {

        if (nilai == Math.floor(nilai)) {
            return String.valueOf((long) nilai);
        }

        return String.valueOf(nilai);
    }


    private void peringatan(String pesan) {

        JOptionPane.showMessageDialog(
            this,
            pesan,
            "Validasi",
            JOptionPane.WARNING_MESSAGE
        );
    }
}
