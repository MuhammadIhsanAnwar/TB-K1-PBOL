package warungaju;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

/**
 * Versi gabungan: logika Supabase milik tim (login, workspace, persistWorkspace,
 * logout) + tampilan baru (header/sidebar datar, tanpa glow, Segoe UI).
 */
public class MainFrame extends JFrame {
    final CardLayout pages = new CardLayout();
    final JPanel pageContainer = new JPanel(pages);
    final AnimatedCardPanel content = new AnimatedCardPanel();
    final java.util.List<Transaksi> transaksi = new ArrayList<>();
    final java.util.List<Produk> produk = new ArrayList<>();
    final Set<String> importedFiles = new HashSet<>();
    boolean actualDataImported;
    final LaporanKeuangan laporan;
    final SupabaseClient supabase;
    final AuthSession session;
    final AppUser user;
    final WorkspaceData workspace;
    private final ExecutorService workspaceSync = createWorkspaceSyncExecutor();
    private boolean welcomeVisible = false;
    private String currentPage = "Dashboard";
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private static ExecutorService createWorkspaceSyncExecutor() {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 1L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(), task ->
                new Thread(task, "warungaju-supabase-sync"));
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    public MainFrame(SupabaseClient supabase, AuthSession session, AppUser user,
                     WorkspaceData workspace) {
        this.supabase = supabase;
        this.session = session;
        this.user = user;
        this.workspace = workspace;
        this.workspace.normalize();
        transaksi.addAll(workspace.toTransactions());
        produk.addAll(workspace.toProducts());
        this.laporan = new LaporanKeuangan(transaksi, produk, workspace.balanceSheet);
        actualDataImported = workspace.actualDataImported;
        setTitle("Warung Aju - Perencanaan dan Simulasi Keuangan UMKM");
        setSize(1360, 860);
        setMinimumSize(new Dimension(1040, 700));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                int answer = JOptionPane.showConfirmDialog(MainFrame.this,
                    "Tutup aplikasi?",
                    "Konfirmasi keluar", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (answer == JOptionPane.YES_OPTION) dispose();
            }
        });
        setLocationRelativeTo(null);
        setIconImages(UI.windowIcons());
        build();
    }

    private void build() {
        content.clearPages();
        pageContainer.removeAll();
        pageContainer.setBackground(UI.BG_DARK);
        navButtons.clear();

        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(true);
        root.setBackground(UI.BG_DARK);
        root.add(header(), BorderLayout.NORTH);
        root.add(sidebar(), BorderLayout.WEST);

        content.addPage("Dashboard", new DashboardPanel(this));
        content.addPage("Produk dan HPP", new ProdukPanel(this));
        content.addPage("Transaksi", new TransaksiPanel(this));
        content.addPage("Pengeluaran", new PengeluaranPanel(this));
        content.addPage("Simulasi Bisnis", new SimulasiPanel(this));
        content.addPage("Prediksi Arus Kas", new ArusKasPanel(this));
        content.addPage("Laporan Keuangan", new LaporanPanel(this));

        root.add(content, BorderLayout.CENTER);
        pageContainer.add(new WelcomePanel(this), "Welcome");
        pageContainer.add(root, "Application");
        setContentPane(pageContainer);
        if (welcomeVisible) {
            pages.show(pageContainer, "Welcome");
        } else {
            pages.show(pageContainer, "Application");
            content.showPage(currentPage);
        }
    }

    private JPanel header() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(true);
        p.setBackground(UI.GLASS_LIGHT);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, UI.GLASS_BORDER),
            BorderFactory.createEmptyBorder(14, 28, 14, 28)
        ));

        JButton brand = new JButton(UI.sideLogoIcon(44));
        brand.setBorder(BorderFactory.createEmptyBorder());
        brand.setContentAreaFilled(false);
        brand.setFocusPainted(false);
        brand.setOpaque(false);
        brand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brand.setToolTipText("Kembali ke Dashboard");
        brand.getAccessibleContext().setAccessibleName("Warung Aju - Kembali ke Dashboard");
        brand.addActionListener(event -> showDashboard());

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        account.setOpaque(false);
        JLabel accountName = new JLabel(user.fullName == null || user.fullName.trim().isEmpty()
            ? user.email : user.fullName);
        accountName.setForeground(UI.TEXT_MUTED);
        accountName.setFont(new Font(UI.FONT, Font.BOLD, 13));
        JButton logout = UI.secondaryButton("Keluar");
        logout.addActionListener(event -> logout());
        JButton accountButton = UI.secondaryButton("Akun");
        accountButton.addActionListener(event -> new AccountDialog(this, () -> {
            build();
            SwingUtilities.updateComponentTreeUI(this);
        }).setVisible(true));
        account.add(accountName);
        account.add(accountButton);
        account.add(logout);
        p.add(brand, BorderLayout.WEST);
        p.add(account, BorderLayout.EAST);
        return p;
    }

    private JPanel sidebar() {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(250, 0));
        p.setOpaque(true);
        p.setBackground(UI.SIDEBAR_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, UI.GLASS_BORDER),
            BorderFactory.createEmptyBorder(22, 12, 18, 12)));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel section = new JLabel("RUANG KERJA");
        section.setForeground(UI.TEXT_MUTED);
        section.setFont(new Font(UI.FONT, Font.BOLD, 11));
        section.setBorder(BorderFactory.createEmptyBorder(0, 12, 14, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(section);

        String[] menus = {"Dashboard", "Produk dan HPP", "Transaksi", "Pengeluaran", "Simulasi Bisnis",
            "Prediksi Arus Kas", "Laporan Keuangan"};

        for (final String menu : menus) {
            JButton b = UI.navButton(menu);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            b.addActionListener(e -> {
                showPage(menu);
            });
            navButtons.put(menu, b);
            UI.setNavActive(b, menu.equals(currentPage));
            p.add(b);
            p.add(Box.createVerticalStrut(5));
        }
        return p;
    }

    public void refresh() {
        content.clearPages();
        content.addPage("Dashboard", new DashboardPanel(this));
        content.addPage("Produk dan HPP", new ProdukPanel(this));
        content.addPage("Transaksi", new TransaksiPanel(this));
        content.addPage("Pengeluaran", new PengeluaranPanel(this));
        content.addPage("Simulasi Bisnis", new SimulasiPanel(this));
        content.addPage("Prediksi Arus Kas", new ArusKasPanel(this));
        content.addPage("Laporan Keuangan", new LaporanPanel(this));
        // clearPages() membuang halaman yang sedang tampil, jadi tampilkan lagi
        // halaman aktif supaya layar tidak kosong setelah data berubah.
        content.showPage(currentPage);
        content.revalidate();
        content.repaint();
    }

    void showDashboard() {
        welcomeVisible = false;
        pages.show(pageContainer, "Application");
        showPage("Dashboard");
    }

    void showPage(String page) {
        welcomeVisible = false;
        currentPage = page;
        pages.show(pageContainer, "Application");
        content.showPage(page);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            UI.setNavActive(entry.getValue(), entry.getKey().equals(page));
        }
    }

    /** Salinan data saat ini untuk dikirim ke Supabase. */
    private WorkspaceData snapshotWorkspace() {
        WorkspaceData snapshot = new WorkspaceData();
        for (Transaksi item : transaksi) {
            snapshot.transactions.add(new WorkspaceData.TransactionData(item));
        }
        for (Produk item : produk) {
            snapshot.products.add(new WorkspaceData.ProductData(item));
        }
        snapshot.actualDataImported = actualDataImported;
        snapshot.hppFormula = workspace.hppFormula;
        snapshot.simulation.ingredientPrice = workspace.simulation.ingredientPrice;
        snapshot.simulation.employeeCount = workspace.simulation.employeeCount;
        snapshot.simulation.salaryPerEmployee = workspace.simulation.salaryPerEmployee;
        snapshot.simulation.operatingHours = workspace.simulation.operatingHours;
        snapshot.simulation.monthlySalesTarget = workspace.simulation.monthlySalesTarget;
        snapshot.simulation.sellingPrice = workspace.simulation.sellingPrice;
        snapshot.cashFlow.startingBalance = workspace.cashFlow.startingBalance;
        snapshot.cashFlow.monthlyIncome = workspace.cashFlow.monthlyIncome;
        snapshot.cashFlow.monthlyExpenses = workspace.cashFlow.monthlyExpenses;
        snapshot.cashFlow.forecastMonths = workspace.cashFlow.forecastMonths;
        snapshot.cashFlow.forecastResult = workspace.cashFlow.forecastResult;
        snapshot.balanceSheet.liabilities = workspace.balanceSheet.liabilities;
        snapshot.balanceSheet.equity = workspace.balanceSheet.equity;
        return snapshot;
    }

    void persistWorkspace() {
        persistWorkspace(null);
    }

    /**
     * Simpan pengaturan simulasi/arus kas, lalu bangun ulang panel LAIN
     * (Dashboard, Laporan) tanpa membuang halaman yang sedang dibuka,
     * supaya hasil hitung di layar tidak hilang.
     */
    void simpanPengaturan() {
        refreshKecualiHalamanIni();
        final WorkspaceData snapshot = snapshotWorkspace();
        try {
            workspaceSync.execute(() -> {
                try {
                    supabase.saveWorkspace(session, snapshot);
                } catch (java.io.IOException ex) {
                    SwingUtilities.invokeLater(() -> {
                        if (isDisplayable()) JOptionPane.showMessageDialog(this,
                            "Perubahan belum tersimpan ke cloud: " + ex.getMessage(),
                            "Sinkronisasi gagal", JOptionPane.ERROR_MESSAGE);
                    });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ex) {
            // Tidak perlu mengganggu pengguna: hasil hitung di layar tetap benar.
        }
    }

    /** Bangun ulang semua panel kecuali halaman yang sedang terbuka. */
    private void refreshKecualiHalamanIni() {
        Map<String, JComponent> lain = new LinkedHashMap<>();
        for (String nama : new String[]{"Dashboard", "Produk dan HPP", "Transaksi", "Pengeluaran",
                "Simulasi Bisnis", "Prediksi Arus Kas", "Laporan Keuangan"}) {
            if (!nama.equals(currentPage)) lain.put(nama, halaman(nama));
        }
        content.gantiHalamanSelain(currentPage, lain);
        content.revalidate();
        content.repaint();
    }

    private JComponent halaman(String nama) {
        if ("Dashboard".equals(nama)) return new DashboardPanel(this);
        if ("Produk dan HPP".equals(nama)) return new ProdukPanel(this);
        if ("Transaksi".equals(nama)) return new TransaksiPanel(this);
        if ("Pengeluaran".equals(nama)) return new PengeluaranPanel(this);
        if ("Simulasi Bisnis".equals(nama)) return new SimulasiPanel(this);
        if ("Prediksi Arus Kas".equals(nama)) return new ArusKasPanel(this);
        return new LaporanPanel(this);
    }

    void persistWorkspace(final Runnable onSuccess) {
        // Semua panel dibangun di constructor dan menyimpan angka hasil hitung.
        // Karena itu setiap perubahan data harus membangun ulang panel di belakang.
        refresh();
        final WorkspaceData snapshot = snapshotWorkspace();
        try {
            workspaceSync.execute(() -> {
                try {
                    supabase.saveWorkspace(session, snapshot);
                    if (onSuccess != null) {
                        SwingUtilities.invokeLater(() -> {
                            if (isDisplayable()) onSuccess.run();
                        });
                    }
                } catch (java.io.IOException ex) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                        "Perubahan belum tersimpan ke cloud: " + ex.getMessage()
                            + ". Periksa koneksi lalu coba simpan kembali.",
                        "Sinkronisasi gagal", JOptionPane.ERROR_MESSAGE));
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ex) {
            JOptionPane.showMessageDialog(this,
                "Sinkronisasi cloud tidak dapat dijalankan: " + ex.getMessage(),
                "Sinkronisasi gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
            "Keluar dari akun Warung Aju sekarang?",
            "Konfirmasi keluar akun", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                supabase.signOut(session);
                return null;
            }

            @Override
            protected void done() {
                String warning = null;
                try {
                    get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    warning = "Proses keluar dari Supabase terhenti.";
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    warning = "Supabase tidak dapat mengakhiri sesi: "
                        + (cause == null || cause.getMessage() == null
                            ? "kesalahan tidak diketahui." : cause.getMessage());
                }
                try {
                    AuthSessionStore.clear();
                } catch (java.io.IOException ex) {
                    warning = (warning == null ? "" : warning + "\n")
                        + "Sesi lokal tidak dapat dihapus: " + ex.getMessage();
                }
                if (warning != null) {
                    JOptionPane.showMessageDialog(MainFrame.this, warning,
                        "Keluar", JOptionPane.WARNING_MESSAGE);
                }
                dispose();
                new AuthFrame(false).setVisible(true);
            }
        }.execute();
    }

}
