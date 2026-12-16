package warungaju;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Dialog akun UMKM: ubah nama, ubah kata sandi, dan hapus akun sendiri. */
public class AccountDialog extends JDialog {
    private interface Task {
        void run() throws java.io.IOException;
    }

    private final MainFrame owner;
    private final Runnable onProfileChanged;
    private final JTextField nameField = UI.input("");
    private final JPasswordField currentPassword = UI.passwordInput();
    private final JPasswordField newPassword = UI.passwordInput();
    private final JPasswordField confirmPassword = UI.passwordInput();
    private final JLabel passwordCriteria = new JLabel("Gunakan 8+ karakter: huruf besar-kecil, angka, dan simbol.");
    private final JLabel passwordMatch = new JLabel("Ulangi kata sandi baru untuk memeriksa kecocokan.");
    private final JLabel status = new JLabel(" ");
    private final JButton saveNameButton = UI.button("Simpan Nama");
    private final JButton changePasswordButton = UI.button("Ubah Kata Sandi");
    private final JButton deleteButton = UI.secondaryButton("Hapus Akun Saya");

    public AccountDialog(MainFrame owner, Runnable onProfileChanged) {
        super(owner, "Akun Saya", true);
        this.owner = owner;
        this.onProfileChanged = onProfileChanged;
        nameField.setText(owner.user.fullName == null ? "" : owner.user.fullName);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));
        root.setBackground(UI.BG_DARK);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        add(form, label("Email: " + owner.user.email));
        add(form, label("Nama"));
        add(form, nameField);
        add(form, saveNameButton);
        status.setForeground(UI.TEXT_MUTED);
        status.setFont(new java.awt.Font(UI.FONT, java.awt.Font.PLAIN, 12));
        add(form, status);
        add(form, label("Kata sandi lama"));
        add(form, UI.passwordFieldWithVisibility(currentPassword));
        add(form, label("Kata sandi baru"));
        add(form, UI.passwordFieldWithVisibility(newPassword));
        passwordCriteria.setForeground(UI.TEXT_MUTED);
        passwordCriteria.setFont(new java.awt.Font(UI.FONT, java.awt.Font.PLAIN, 11));
        add(form, passwordCriteria);
        add(form, label("Ulangi kata sandi baru"));
        add(form, UI.passwordFieldWithVisibility(confirmPassword));
        passwordMatch.setForeground(UI.TEXT_MUTED);
        passwordMatch.setFont(new java.awt.Font(UI.FONT, java.awt.Font.PLAIN, 11));
        add(form, passwordMatch);
        add(form, changePasswordButton);
        form.add(Box.createVerticalStrut(8));
        add(form, deleteButton);
        root.add(form, BorderLayout.CENTER);
        setContentPane(root);
        setSize(500, 690);
        setMinimumSize(new Dimension(460, 640));
        setLocationRelativeTo(owner);

        saveNameButton.addActionListener(event -> saveName());
        changePasswordButton.addActionListener(event -> changePassword());
        deleteButton.addActionListener(event -> deleteAccount());
        DocumentListener listener = new DocumentListener() {
            public void insertUpdate(DocumentEvent event) { updatePasswordIndicator(); }
            public void removeUpdate(DocumentEvent event) { updatePasswordIndicator(); }
            public void changedUpdate(DocumentEvent event) { updatePasswordIndicator(); }
        };
        newPassword.getDocument().addDocumentListener(listener);
        confirmPassword.getDocument().addDocumentListener(listener);
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UI.TEXT_LIGHT);
        return label;
    }

    private void saveName() {
        final String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama tidak boleh kosong.");
            return;
        }
        execute("Menyimpan nama...", () -> owner.supabase.updateOwnName(owner.session, name), () -> {
            owner.user.fullName = name;
            onProfileChanged.run();
            status.setText("Nama tersimpan.");
            status.setForeground(UI.GREEN);
            JOptionPane.showMessageDialog(this, "Nama berhasil diperbarui.");
        });
    }

    private void changePassword() {
        char[] old = currentPassword.getPassword();
        char[] first = newPassword.getPassword();
        char[] second = confirmPassword.getPassword();
        boolean valid = old.length > 0 && AuthFrame.passwordCriteriaScore(first) == 5
            && Arrays.equals(first, second);
        final String oldPassword = new String(old);
        final String password = new String(first);
        Arrays.fill(old, '\0');
        Arrays.fill(first, '\0');
        Arrays.fill(second, '\0');
        if (!valid) {
            JOptionPane.showMessageDialog(this,
                "Masukkan kata sandi lama. Kata sandi baru harus memenuhi seluruh kriteria dan konfirmasinya sama.");
            return;
        }
        execute("Memeriksa dan mengubah kata sandi...", () -> {
            owner.supabase.verifyCurrentPassword(owner.session, oldPassword);
            owner.supabase.changePassword(owner.session, password);
        }, () -> {
            currentPassword.setText("");
            newPassword.setText("");
            confirmPassword.setText("");
            JOptionPane.showMessageDialog(this, "Kata sandi berhasil diubah.");
        });
    }

    private void add(JPanel form, java.awt.Component component) {
        if (component instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) component).setAlignmentX(LEFT_ALIGNMENT);
            ((javax.swing.JComponent) component).setMaximumSize(
                new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        }
        form.add(component);
        form.add(Box.createVerticalStrut(7));
    }

    private void updatePasswordIndicator() {
        char[] password = newPassword.getPassword();
        char[] confirmation = confirmPassword.getPassword();
        try {
            int score = AuthFrame.passwordCriteriaScore(password);
            passwordCriteria.setText(score == 0 ? "Gunakan 8+ karakter: huruf besar-kecil, angka, dan simbol."
                : "Kekuatan kata sandi: " + AuthFrame.passwordStrengthLevel(score)
                    + " (" + score + "/5 syarat)");
            passwordCriteria.setForeground(score == 5 ? UI.GREEN : score <= 2 ? UI.RED : UI.AMBER);
            if (confirmation.length == 0) {
                passwordMatch.setText("Ulangi kata sandi baru untuk memeriksa kecocokan.");
                passwordMatch.setForeground(UI.TEXT_MUTED);
            } else if (Arrays.equals(password, confirmation)) {
                passwordMatch.setText("Kata sandi baru cocok.");
                passwordMatch.setForeground(UI.GREEN);
            } else {
                passwordMatch.setText("Kata sandi baru belum cocok.");
                passwordMatch.setForeground(UI.RED);
            }
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    private void deleteAccount() {
        int answer = JOptionPane.showConfirmDialog(this,
            "Hapus PERMANEN akun ini beserta seluruh data keuangan?\n"
                + "Tindakan ini tidak dapat dibatalkan.",
            "Hapus akun", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        execute("Menghapus akun...", () -> owner.supabase.deleteOwnAccount(owner.session), () -> {
            try {
                AuthSessionStore.clear();
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Akun terhapus, tetapi sesi lokal tidak dapat dihapus: " + ex.getMessage(),
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            owner.dispose();
            dispose();
            new AuthFrame(false).setVisible(true);
        });
    }

    private void execute(final String loadingMessage, final Task task, final Runnable onSuccess) {
        status.setText(loadingMessage);
        status.setForeground(UI.TEXT_MUTED);
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                task.run();
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    onSuccess.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    status.setText("Tidak tersimpan. Coba lagi.");
                    status.setForeground(UI.RED);
                    JOptionPane.showMessageDialog(AccountDialog.this,
                        cause == null || cause.getMessage() == null
                            ? "Permintaan gagal." : cause.getMessage(),
                        "Gagal", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        nameField.setEnabled(!busy);
        saveNameButton.setEnabled(!busy);
        changePasswordButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
    }
}
