package warungaju;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

public class AdminFrame extends JFrame {
    private static final int NUMBER_COLUMN = 0;
    private static final int NAME_COLUMN = 2;
    private static final int LAST_ACTIVE_COLUMN = 5;
    private static final int CREATED_COLUMN = 6;
    private static final int VERIFIED_COLUMN = 7;
    private static final int INTERNAL_ID_COLUMN = 8;
    private static final ZoneId WIB_ZONE = ZoneId.of("Asia/Jakarta");
    private static final DateTimeFormatter WIB_FORMAT =
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss 'WIB'", Locale.ROOT)
            .withZone(WIB_ZONE);
    private static final DateTimeFormatter CLOCK_FORMAT =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy HH:mm:ss 'WIB'",
            new Locale("id", "ID")).withZone(WIB_ZONE);

    private final SupabaseClient client;
    private final AuthSession session;
    private final JLabel clockLabel = new JLabel();
    private final Timer clockTimer = new Timer(1000, event -> updateClock());
    private final DefaultTableModel model = new DefaultTableModel(
        new String[]{"Nomor", "Email", "Nama", "Role", "Status", "Terakhir aktif",
            "Dibuat", "Diverifikasi", "ID internal"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    private final JButton refreshButton = UI.button("Muat Ulang");
    private final JButton changePasswordButton = UI.secondaryButton("Ubah Kata Sandi Saya");
    private final JButton toggleButton = UI.secondaryButton("Aktifkan / Nonaktifkan");
    private final JButton deleteButton = UI.secondaryButton("Hapus Akun Terpilih");
    private final JComboBox<String> sortOptions = new JComboBox<>(new String[]{
        "Nama (A-Z)", "Nama (Z-A)", "Dibuat (terbaru)", "Dibuat (terlama)",
        "Terakhir aktif (terbaru)", "Terakhir aktif (terlama)"
    });
    private final JComboBox<Integer> rowsPerPage = new JComboBox<>(
        new Integer[]{10, 25, 50, 100});
    private final JButton previousPageButton = UI.secondaryButton("Sebelumnya");
    private final JButton nextPageButton = UI.secondaryButton("Berikutnya");
    private final JLabel pageInfo = new JLabel();
    private JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private boolean actionsEnabled = true;
    private int currentPage;

    public AdminFrame(SupabaseClient client, AuthSession session, AppUser user) {
        this.client = client;
        this.session = session;
        setTitle("Warung Aju - Super Admin");
        setIconImages(UI.windowIcons());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                int answer = JOptionPane.showConfirmDialog(AdminFrame.this,
                    "Tutup aplikasi?",
                    "Konfirmasi keluar", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (answer == JOptionPane.YES_OPTION) dispose();
            }

            @Override
            public void windowClosed(WindowEvent event) {
                clockTimer.stop();
            }
        });
        setSize(1240, 780);
        setMinimumSize(new java.awt.Dimension(1080, 660));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(20, 20));
        root.setBorder(BorderFactory.createEmptyBorder(28, 30, 30, 30));
        root.setBackground(UI.BG_DARK);

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        JLabel title = UI.htmlLabel("<html><h1 style='color:#DFFF00'>Panel Super Admin</h1>"
            + "<font color='#C8D0FF'>Semua akun terdaftar di Warung Aju</font></html>");
        title.setFont(new Font(UI.FONT, Font.PLAIN, 14));
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(UI.markIcon(56)));
        brand.add(title);
        JPanel identity = new JPanel(new BorderLayout(16, 0));
        identity.setOpaque(false);
        identity.add(brand, BorderLayout.WEST);
        JPanel accountInfo = new JPanel();
        accountInfo.setOpaque(false);
        accountInfo.setLayout(new javax.swing.BoxLayout(accountInfo,
            javax.swing.BoxLayout.Y_AXIS));
        clockLabel.setForeground(UI.TEXT_LIGHT);
        clockLabel.setFont(new Font(UI.FONT, Font.BOLD, 14));
        clockLabel.setHorizontalAlignment(JLabel.RIGHT);
        clockLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel emailLabel = new JLabel(user.email);
        emailLabel.setForeground(UI.TEXT_MUTED);
        emailLabel.setFont(new Font(UI.FONT, Font.PLAIN, 13));
        emailLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        accountInfo.add(clockLabel);
        accountInfo.add(emailLabel);
        identity.add(accountInfo, BorderLayout.EAST);
        header.add(identity, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton logout = UI.secondaryButton("Keluar");
        actions.add(changePasswordButton);
        actions.add(toggleButton);
        actions.add(deleteButton);
        actions.add(refreshButton);
        actions.add(logout);
        header.add(actions, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);
        updateClock();
        clockTimer.start();

        table = new JTable(model);
        table.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> updateSelectionActions());
        UI.styleTable(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        sorter = createTableSorter(model);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(INTERNAL_ID_COLUMN).setMinWidth(0);
        table.getColumnModel().getColumn(INTERNAL_ID_COLUMN).setMaxWidth(0);
        table.getColumnModel().getColumn(INTERNAL_ID_COLUMN).setPreferredWidth(0);
        table.removeColumn(table.getColumnModel().getColumn(INTERNAL_ID_COLUMN));
        table.getColumnModel().getColumn(NUMBER_COLUMN).setCellRenderer(new RowNumberRenderer());
        table.getColumnModel().getColumn(LAST_ACTIVE_COLUMN).setCellRenderer(new WibDateRenderer());
        table.getColumnModel().getColumn(CREATED_COLUMN).setCellRenderer(new WibDateRenderer());
        table.getColumnModel().getColumn(VERIFIED_COLUMN).setCellRenderer(new WibDateRenderer());

        JPanel tablePanel = new JPanel(new BorderLayout(0, 12));
        tablePanel.setOpaque(false);
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterBar.setOpaque(false);
        JLabel sortLabel = new JLabel("Urutkan:");
        sortLabel.setForeground(UI.TEXT_MUTED);
        filterBar.add(sortLabel);
        sortOptions.setPreferredSize(new java.awt.Dimension(220, 42));
        filterBar.add(sortOptions);
        JLabel selectionHint = new JLabel("Ctrl/Shift + klik untuk memilih beberapa akun");
        selectionHint.setForeground(UI.TEXT_MUTED);
        filterBar.add(selectionHint);
        tablePanel.add(filterBar, BorderLayout.NORTH);
        JScrollPane tableScrollPane = UI.scrollPane(table);
        tableScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        tablePanel.add(tableScrollPane, BorderLayout.CENTER);
        tablePanel.add(paginationBar(), BorderLayout.SOUTH);
        root.add(tablePanel, BorderLayout.CENTER);
        setContentPane(root);

        refreshButton.addActionListener(event -> loadUsers());
        sortOptions.addActionListener(event -> {
            currentPage = 0;
            applySortChoice(sorter, sortOptions.getSelectedIndex());
            updatePagination();
        });
        rowsPerPage.addActionListener(event -> {
            currentPage = 0;
            updatePagination();
        });
        previousPageButton.addActionListener(event -> {
            currentPage--;
            updatePagination();
        });
        nextPageButton.addActionListener(event -> {
            currentPage++;
            updatePagination();
        });
        applySortChoice(sorter, 0);
        changePasswordButton.addActionListener(event -> changePassword());
        toggleButton.addActionListener(event -> toggleActive());
        deleteButton.addActionListener(event -> deleteSelectedUser());
        logout.addActionListener(event -> logout());
        loadUsers();
    }

    private JPanel paginationBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel pageSizePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pageSizePanel.setOpaque(false);
        JLabel pageSizeLabel = new JLabel("Baris per halaman:");
        pageSizeLabel.setForeground(UI.TEXT_MUTED);
        rowsPerPage.setPreferredSize(new Dimension(82, 40));
        pageSizePanel.add(pageSizeLabel);
        pageSizePanel.add(rowsPerPage);
        pageInfo.setForeground(UI.TEXT_MUTED);
        pageSizePanel.add(pageInfo);
        bar.add(pageSizePanel, BorderLayout.WEST);

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navigation.setOpaque(false);
        navigation.add(previousPageButton);
        navigation.add(nextPageButton);
        bar.add(navigation, BorderLayout.EAST);
        return bar;
    }

    private void loadUsers() {
        setActionsEnabled(false);
        sorter.setRowFilter(null);
        currentPage = 0;
        model.setRowCount(0);
        model.addRow(new Object[]{"", "Memuat data pengguna...", "", "", "", "", "", "", null});
        resizeColumnsToContent();
        updatePagination();
        new SwingWorker<List<AppUser>, Void>() {
            @Override
            protected List<AppUser> doInBackground() throws Exception {
                return client.getAllProfiles(session);
            }

            @Override
            protected void done() {
                try {
                    List<AppUser> users = get();
                    sorter.setRowFilter(null);
                    model.setRowCount(0);
                    int number = 1;
                    for (AppUser user : users) {
                        model.addRow(new Object[]{number++, user.email, user.fullName, user.role,
                            user.active ? "Aktif" : "Nonaktif",
                            parseTimestamp(user.lastActiveAt), parseTimestamp(user.createdAt),
                            parseTimestamp(user.verifiedAt), user.id});
                    }
                    if (users.isEmpty()) {
                        model.addRow(new Object[]{"", "Belum ada pengguna.", "", "", "", "",
                            "", "", null});
                    }
                    resizeColumnsToContent();
                    updatePagination();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                } catch (IllegalArgumentException ex) {
                    showError(ex);
                } finally {
                    setActionsEnabled(true);
                }
            }
        }.execute();
    }

    private interface IoAction {
        void run() throws java.io.IOException;
    }

    private void setActionsEnabled(boolean enabled) {
        actionsEnabled = enabled;
        refreshButton.setEnabled(enabled);
        changePasswordButton.setEnabled(enabled);
        rowsPerPage.setEnabled(enabled);
        updatePaginationControls();
        updateSelectionActions();
    }

    private int pageSize() {
        return (Integer) rowsPerPage.getSelectedItem();
    }

    private void updatePagination() {
        int pageSize = pageSize();
        int totalRows = model.getRowCount();
        int pageCount = Math.max(1, (totalRows + pageSize - 1) / pageSize);
        currentPage = Math.max(0, Math.min(currentPage, pageCount - 1));

        sorter.setRowFilter(null);
        sorter.sort();
        int firstSortedRow = currentPage * pageSize;
        int lastSortedRow = Math.min(firstSortedRow + pageSize, totalRows);
        boolean[] visibleRows = new boolean[totalRows];
        for (int viewRow = firstSortedRow; viewRow < lastSortedRow; viewRow++) {
            visibleRows[sorter.convertRowIndexToModel(viewRow)] = true;
        }
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                int modelRow = entry.getIdentifier();
                return modelRow >= 0 && modelRow < visibleRows.length && visibleRows[modelRow];
            }
        });

        if (totalRows == 0) {
            pageInfo.setText("Belum ada akun");
        } else {
            pageInfo.setText("Halaman " + (currentPage + 1) + " dari " + pageCount
                + " · " + (firstSortedRow + 1) + "–" + lastSortedRow
                + " dari " + totalRows + " akun");
        }
        updatePaginationControls();
        table.repaint();
    }

    private void updatePaginationControls() {
        int pageCount = Math.max(1, (model.getRowCount() + pageSize() - 1) / pageSize());
        previousPageButton.setEnabled(actionsEnabled && currentPage > 0);
        nextPageButton.setEnabled(actionsEnabled && currentPage + 1 < pageCount);
    }

    private void resizeColumnsToContent() {
        FontMetrics cellMetrics = table.getFontMetrics(table.getFont());
        FontMetrics headerMetrics = table.getTableHeader()
            .getFontMetrics(table.getTableHeader().getFont());
        for (int viewColumn = 0; viewColumn < table.getColumnCount(); viewColumn++) {
            TableColumn column = table.getColumnModel().getColumn(viewColumn);
            int modelColumn = column.getModelIndex();
            String header = String.valueOf(column.getHeaderValue());
            int width = headerMetrics.stringWidth(header) + 32;
            for (int row = 0; row < model.getRowCount(); row++) {
                Object value = model.getValueAt(row, modelColumn);
                String text;
                if (modelColumn == NUMBER_COLUMN) {
                    text = Integer.toString(row + 1);
                } else if (value instanceof Instant) {
                    text = WIB_FORMAT.format((Instant) value);
                } else {
                    text = value == null ? "" : String.valueOf(value);
                }
                width = Math.max(width, cellMetrics.stringWidth(text) + 32);
            }
            column.setPreferredWidth(width);
            column.setWidth(width);
        }
    }

    private void updateSelectionActions() {
        if (table == null) return;
        int row = table.getSelectedRow();
        boolean validSelection = row >= 0;
        boolean singleSelection = table.getSelectedRowCount() == 1;
        boolean superAdmin = validSelection
            && "super_admin".equals(model.getValueAt(table.convertRowIndexToModel(row), 3));
        toggleButton.setEnabled(actionsEnabled && singleSelection && !superAdmin);
        deleteButton.setEnabled(actionsEnabled && validSelection);
    }

    /** Mengembalikan {id, email, role, status} baris terpilih, atau null bila tidak valid. */
    private String[] selectedUser() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih satu akun pada tabel terlebih dahulu.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String id = String.valueOf(model.getValueAt(modelRow, INTERNAL_ID_COLUMN));
        try {
            java.util.UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Baris yang dipilih bukan data akun.");
            return null;
        }
        return new String[]{id, String.valueOf(model.getValueAt(modelRow, 1)),
            String.valueOf(model.getValueAt(modelRow, 3)),
            String.valueOf(model.getValueAt(modelRow, 4))};
    }

    static TableRowSorter<DefaultTableModel> createTableSorter(
            DefaultTableModel tableModel) {
        TableRowSorter<DefaultTableModel> result = new TableRowSorter<>(tableModel);
        result.setComparator(NAME_COLUMN, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        Comparator<Instant> timestampComparator =
            Comparator.nullsFirst(Comparator.<Instant>naturalOrder());
        result.setComparator(LAST_ACTIVE_COLUMN, timestampComparator);
        result.setComparator(CREATED_COLUMN, timestampComparator);
        result.setComparator(VERIFIED_COLUMN, timestampComparator);
        result.setSortable(NUMBER_COLUMN, false);
        result.setSortable(INTERNAL_ID_COLUMN, false);
        return result;
    }

    static void applySortChoice(TableRowSorter<DefaultTableModel> tableSorter, int choice) {
        int column;
        SortOrder order;
        switch (choice) {
            case 0:
                column = NAME_COLUMN;
                order = SortOrder.ASCENDING;
                break;
            case 1:
                column = NAME_COLUMN;
                order = SortOrder.DESCENDING;
                break;
            case 2:
                column = CREATED_COLUMN;
                order = SortOrder.DESCENDING;
                break;
            case 3:
                column = CREATED_COLUMN;
                order = SortOrder.ASCENDING;
                break;
            case 4:
                column = LAST_ACTIVE_COLUMN;
                order = SortOrder.DESCENDING;
                break;
            case 5:
                column = LAST_ACTIVE_COLUMN;
                order = SortOrder.ASCENDING;
                break;
            default:
                throw new IllegalArgumentException("Pilihan pengurutan tidak valid.");
        }
        tableSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(column, order)));
    }

    static Instant parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.trim().isEmpty()) return null;
        try {
            return Instant.parse(timestamp.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                "Format waktu dari Supabase tidak valid: " + timestamp, ex);
        }
    }

    static String formatWib(String timestamp) {
        Instant instant = parseTimestamp(timestamp);
        return instant == null ? "" : WIB_FORMAT.format(instant);
    }

    static String formatClock(Instant instant) {
        if (instant == null) throw new IllegalArgumentException("Waktu tidak boleh kosong.");
        return CLOCK_FORMAT.format(instant);
    }

    private void updateClock() {
        clockLabel.setText(formatClock(Instant.now()));
    }

    private class RowNumberRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable source, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setText(Integer.toString(currentPage * pageSize() + row + 1));
            setHorizontalAlignment(CENTER);
            if (!selected) {
                setBackground(row % 2 == 0 ? UI.GLASS_LIGHT : UI.ROW_ALT);
                setForeground(UI.TEXT_LIGHT);
            }
            return this;
        }
    }

    private static class WibDateRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable source, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setText(value instanceof Instant ? WIB_FORMAT.format((Instant) value) : "");
            if (!selected) {
                setBackground(row % 2 == 0 ? UI.GLASS_LIGHT : UI.ROW_ALT);
                setForeground(UI.TEXT_LIGHT);
            }
            return this;
        }
    }

    private void toggleActive() {
        final String[] selected = selectedUser();
        if (selected == null) return;
        if ("super_admin".equals(selected[2])) {
            JOptionPane.showMessageDialog(this, "Akun Super Admin tidak dapat diubah dari panel ini.");
            return;
        }
        final boolean activate = "Nonaktif".equals(selected[3]);
        int answer = JOptionPane.showConfirmDialog(this,
            (activate ? "Aktifkan kembali akun " : "Nonaktifkan akun ") + selected[1] + "?",
            "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        runAction(() -> client.setUserActive(session, selected[0], activate));
    }

    private void deleteSelectedUser() {
        final List<String[]> selected = selectedUsers();
        if (selected == null) return;
        for (String[] user : selected) {
            if ("super_admin".equals(user[2])) {
                JOptionPane.showMessageDialog(this,
                    "Akun Super Admin tidak dapat dihapus dari panel ini. "
                        + "Hapus pilihan akun Super Admin terlebih dahulu.");
                return;
            }
        }
        StringBuilder emails = new StringBuilder();
        for (String[] user : selected) {
            if (emails.length() > 0) emails.append("\n");
            emails.append("• ").append(user[1]);
        }
        int answer = JOptionPane.showConfirmDialog(this,
            "Hapus PERMANEN " + selected.size() + " akun berikut beserta seluruh data "
                + "keuangannya?\n" + emails + "\nTindakan ini tidak dapat dibatalkan.",
            "Hapus akun terpilih", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;

        List<String> userIds = new ArrayList<>();
        for (String[] user : selected) userIds.add(user[0]);
        setActionsEnabled(false);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return client.deleteUsers(session, userIds);
            }

            @Override
            protected void done() {
                try {
                    int deleted = get();
                    JOptionPane.showMessageDialog(AdminFrame.this,
                        deleted + " akun berhasil dihapus.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showActionError(ex);
                } catch (ExecutionException ex) {
                    showActionError(ex.getCause());
                } finally {
                    loadUsers();
                }
            }
        }.execute();
    }

    private List<String[]> selectedUsers() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "Pilih satu atau beberapa akun pada tabel.");
            return null;
        }
        List<String[]> selected = new ArrayList<>();
        for (int row : rows) {
            int modelRow = table.convertRowIndexToModel(row);
            String id = String.valueOf(model.getValueAt(modelRow, INTERNAL_ID_COLUMN));
            try {
                java.util.UUID.fromString(id);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Pilihan memuat baris yang bukan data akun.");
                return null;
            }
            selected.add(new String[]{id, String.valueOf(model.getValueAt(modelRow, 1)),
                String.valueOf(model.getValueAt(modelRow, 3)),
                String.valueOf(model.getValueAt(modelRow, 4))});
        }
        return selected;
    }

    private void changePassword() {
        final JPasswordField newPasswordField = new JPasswordField();
        final JPasswordField confirmPasswordField = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Kata sandi baru (minimal 8 karakter)"));
        form.add(newPasswordField);
        form.add(new JLabel("Ulangi kata sandi baru"));
        form.add(confirmPasswordField);
        int choice = JOptionPane.showConfirmDialog(this, form, "Ubah Kata Sandi",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) return;

        char[] entered = newPasswordField.getPassword();
        char[] repeated = confirmPasswordField.getPassword();
        boolean valid = entered.length >= 8 && java.util.Arrays.equals(entered, repeated);
        java.util.Arrays.fill(repeated, '\0');
        if (!valid) {
            java.util.Arrays.fill(entered, '\0');
            JOptionPane.showMessageDialog(this,
                "Kata sandi minimal 8 karakter dan konfirmasi harus sama.");
            return;
        }
        final String password = new String(entered);
        java.util.Arrays.fill(entered, '\0');

        setActionsEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.changePassword(session, password);
                return null;
            }

            @Override
            protected void done() {
                setActionsEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(AdminFrame.this,
                        "Kata sandi Super Admin berhasil diubah.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showActionError(ex);
                } catch (ExecutionException ex) {
                    showActionError(ex.getCause());
                }
            }
        }.execute();
    }

    private void showActionError(Throwable error) {
        JOptionPane.showMessageDialog(this,
            error == null || error.getMessage() == null
                ? "Aksi gagal." : error.getMessage(),
            "Aksi gagal", JOptionPane.ERROR_MESSAGE);
    }

    private void runAction(final IoAction action) {
        setActionsEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    JOptionPane.showMessageDialog(AdminFrame.this,
                        cause == null || cause.getMessage() == null
                            ? "Aksi gagal." : cause.getMessage(),
                        "Aksi gagal", JOptionPane.ERROR_MESSAGE);
                }
                loadUsers();
            }
        }.execute();
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
            "Keluar dari akun Super Admin sekarang?",
            "Konfirmasi keluar akun", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        setActionsEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.signOut(session);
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
                    JOptionPane.showMessageDialog(AdminFrame.this, warning,
                        "Keluar", JOptionPane.WARNING_MESSAGE);
                }
                dispose();
                new AuthFrame(false).setVisible(true);
            }
        }.execute();
    }

    private void showError(Throwable error) {
        sorter.setRowFilter(null);
        model.setRowCount(0);
        currentPage = 0;
        resizeColumnsToContent();
        updatePagination();
        JOptionPane.showMessageDialog(this,
            error == null || error.getMessage() == null
                ? "Gagal memuat pengguna." : error.getMessage(),
            "Gagal memuat pengguna", JOptionPane.ERROR_MESSAGE);
    }
}
