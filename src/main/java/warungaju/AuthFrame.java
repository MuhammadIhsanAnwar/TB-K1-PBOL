package warungaju;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.net.SocketTimeoutException;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class AuthFrame extends JFrame {
    private static final String EMAIL_PATTERN =
        "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~.-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?"
            + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$";
    private final SupabaseClient client = new SupabaseClient();
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards) {
        @Override
        public Dimension getPreferredSize() {
            for (Component card : getComponents()) {
                if (card.isVisible()) {
                    Dimension preferred = card.getPreferredSize();
                    return new Dimension(Math.min(440, preferred.width), preferred.height);
                }
            }
            return new Dimension(440, 300);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(440, getPreferredSize().height);
        }
    };
    private final JTextField loginEmail = UI.input("");
    private final JPasswordField loginPassword = UI.passwordInput();
    private final JTextField resetPasswordEmail = UI.input("");
    private final JTextField resetPasswordCode = UI.input("");
    private final JPasswordField resetPasswordNew = UI.passwordInput();
    private final JPasswordField resetPasswordConfirm = UI.passwordInput();
    private final JLabel resetPasswordStrengthHint = new JLabel(
        "Gunakan 8+ karakter: huruf besar-kecil, angka, dan simbol.");
    private final JLabel resetPasswordMatchHint = new JLabel(
        "Ulangi kata sandi baru untuk memeriksa kecocokan.");
    private final JTextField verificationCode = UI.input("");
    private final JTextField registerName = UI.input("");
    private final JTextField registerEmail = UI.input("");
    private final JLabel registerEmailHint = new JLabel("Gunakan format nama@domain.com");
    private final JPasswordField registerPassword = UI.passwordInput();
    private final JPasswordField confirmPassword = UI.passwordInput();
    private final JLabel confirmPasswordHint = new JLabel(
        "Ulangi kata sandi untuk memeriksa kecocokan");
    private final JLabel passwordStrengthLabel = new JLabel(
        "Kekuatan kata sandi: Belum diisi");
    private final JProgressBar passwordStrengthBar = new JProgressBar(0, 5);
    private final JButton loginButton = UI.button("Masuk");
    private final JButton registerButton = UI.button("Buat Akun UMKM");
    private final JButton showLoginButton = UI.secondaryButton("Masuk");
    private final JButton showRegisterButton = UI.secondaryButton("Daftar");
    private final JButton forgotPasswordButton = UI.secondaryButton("Lupa kata sandi?");
    private final JButton sendPasswordResetButton = UI.button("Kirim Kode Reset");
    private final JButton verifyPasswordResetCodeButton = UI.button("Verifikasi Kode");
    private final JButton completePasswordResetButton = UI.button("Ubah Kata Sandi");
    private final JButton cancelPasswordResetButton = UI.secondaryButton("Kembali ke Masuk");
    private final JButton verifySignupButton = UI.button("Verifikasi Email");
    private final JButton resendVerificationButton = UI.secondaryButton("Kirim ulang email");
    private final JButton returnToLoginButton = UI.button("Kembali ke Masuk");
    private final JPanel tabs = new JPanel(new GridLayout(1, 2, 8, 0));
    private final JLabel verificationMessage = new JLabel("", JLabel.CENTER);
    private final JLabel resetPasswordMessage = new JLabel("", JLabel.CENTER);
    private String pendingVerificationEmail;
    private AuthSession pendingPasswordResetSession;
    private JPanel resetPasswordCodeFields;
    private JPanel resetPasswordFields;
    private JPanel passwordResetForm;
    private Timer resetCodeCooldownTimer;
    private int resetCodeSecondsRemaining;
    private Timer resendCooldownTimer;
    private int resendSecondsRemaining;
    private boolean busy;
    private final Runnable startupLoadingDismissed;

    /** Panel dasar yang bisa di-scroll bila isi lebih tinggi dari jendela, tetap rata tengah bila muat. */
    private static class ScrollRoot extends JPanel implements javax.swing.Scrollable {
        ScrollRoot() {
            super(new GridBagLayout());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visible, int orientation,
                int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visible, int orientation,
                int direction) {
            return Math.max(24, visible.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            java.awt.Container parent = getParent();
            return parent instanceof javax.swing.JViewport
                && parent.getHeight() > getPreferredSize().height;
        }
    }

    public AuthFrame() {
        this(true, null);
    }

    AuthFrame(boolean restoreSessionOnOpen) {
        this(restoreSessionOnOpen, null);
    }

    AuthFrame(boolean restoreSessionOnOpen, Runnable startupLoadingDismissed) {
        this.startupLoadingDismissed = startupLoadingDismissed;
        setTitle("Warung Aju - Masuk");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(660, 680);
        setMinimumSize(new Dimension(580, 620));
        setLocationRelativeTo(null);

        JPanel root = new ScrollRoot();
        root.setBorder(BorderFactory.createEmptyBorder(32, 42, 34, 42));
        root.setBackground(UI.BG_DARK);
        JLabel logo = new JLabel(UI.logoIcon(120));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setHorizontalAlignment(JLabel.CENTER);
        if (!UI.windowIcons().isEmpty()) {
            setIconImages(UI.windowIcons());
        }
        JLabel title = UI.htmlLabel("<html><div style='text-align:center'>"
            + "<font color='#C8D0FF'> </font></div></html>");
        title.setFont(new Font(UI.FONT, Font.PLAIN, 14));
        title.setHorizontalAlignment(JLabel.CENTER);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginEmail.putClientProperty("JTextField.placeholderText", "nama@usaha.id");
        loginEmail.setPreferredSize(new Dimension(320, 42));
        loginPassword.setPreferredSize(new Dimension(320, 42));
        resetPasswordEmail.putClientProperty("JTextField.placeholderText", "nama@usaha.id");
        resetPasswordCode.putClientProperty("JTextField.placeholderText", "Kode 6 angka");
        verificationCode.putClientProperty("JTextField.placeholderText", "Kode 6 angka");
        registerEmail.putClientProperty("JTextField.placeholderText", "nama@usaha.id");
        registerName.putClientProperty("JTextField.placeholderText", "Nama pemilik atau usaha");
        registerEmail.setPreferredSize(new Dimension(320, 42));
        registerPassword.setPreferredSize(new Dimension(320, 42));
        confirmPassword.setPreferredSize(new Dimension(320, 42));
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            registerButton.getPreferredSize().height));
        completePasswordResetButton.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            completePasswordResetButton.getPreferredSize().height));
        registerEmailHint.setFont(new Font(UI.FONT, Font.PLAIN, 11));
        registerEmailHint.setForeground(UI.TEXT_MUTED);
        confirmPasswordHint.setFont(new Font(UI.FONT, Font.PLAIN, 11));
        confirmPasswordHint.setForeground(UI.TEXT_MUTED);
        resetPasswordStrengthHint.setFont(new Font(UI.FONT, Font.PLAIN, 11));
        resetPasswordStrengthHint.setForeground(UI.TEXT_MUTED);
        resetPasswordMatchHint.setFont(new Font(UI.FONT, Font.PLAIN, 11));
        resetPasswordMatchHint.setForeground(UI.TEXT_MUTED);
        cardPanel.setOpaque(false);
        cardPanel.add(loginPanel(), "login");
        cardPanel.add(passwordResetPanel(), "password-reset");
        cardPanel.add(registerPanel(), "register");
        cardPanel.add(verificationPanel(), "verification");
        cards.show(cardPanel, "login");
        cardPanel.setMaximumSize(new Dimension(440, Integer.MAX_VALUE));
        cardPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        tabs.setOpaque(false);
        tabs.add(showLoginButton);
        tabs.add(showRegisterButton);
        tabs.setAlignmentX(Component.CENTER_ALIGNMENT);
        tabs.setMaximumSize(new Dimension(Integer.MAX_VALUE, tabs.getPreferredSize().height));

        JPanel content = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                Dimension preferred = super.getPreferredSize();
                preferred.width = 440;
                return preferred;
            }
        };
        
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setMaximumSize(new Dimension(440, Integer.MAX_VALUE));
        content.add(logo);
        content.add(Box.createVerticalStrut(10));
        content.add(title);
        content.add(Box.createVerticalStrut(18));
        content.add(cardPanel);
        content.add(Box.createVerticalStrut(16));
        content.add(tabs);
        root.add(content);
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(root);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(
            javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getViewport().setBackground(UI.BG_DARK);
        setContentPane(scroll);

        loginButton.addActionListener(event -> signIn());
        registerButton.addActionListener(event -> signUp());
        forgotPasswordButton.addActionListener(event -> showPasswordReset());
        sendPasswordResetButton.addActionListener(event -> sendPasswordReset());
        verifyPasswordResetCodeButton.addActionListener(event -> verifyPasswordResetCode());
        completePasswordResetButton.addActionListener(event -> completePasswordReset());
        cancelPasswordResetButton.addActionListener(event -> showLogin());
        verifySignupButton.addActionListener(event -> verifySignup());
        resendVerificationButton.addActionListener(event -> resendVerification());
        returnToLoginButton.addActionListener(event -> showLogin());
        showLoginButton.addActionListener(event -> showLogin());
        showRegisterButton.addActionListener(event -> showCard("register"));
        registerPassword.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updatePasswordStrength();
                updatePasswordMatchIndicator();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updatePasswordStrength();
                updatePasswordMatchIndicator();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updatePasswordStrength();
                updatePasswordMatchIndicator();
            }
        });
        confirmPassword.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updatePasswordMatchIndicator();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updatePasswordMatchIndicator();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updatePasswordMatchIndicator();
            }
        });
        DocumentListener resetPasswordListener = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { updateResetPasswordIndicators(); }
            @Override public void removeUpdate(DocumentEvent event) { updateResetPasswordIndicators(); }
            @Override public void changedUpdate(DocumentEvent event) { updateResetPasswordIndicators(); }
        };
        resetPasswordNew.getDocument().addDocumentListener(resetPasswordListener);
        resetPasswordConfirm.getDocument().addDocumentListener(resetPasswordListener);
        registerEmail.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateEmailFormatIndicator();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateEmailFormatIndicator();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateEmailFormatIndicator();
            }
        });
        if (restoreSessionOnOpen) {
            SwingUtilities.invokeLater(this::restoreSavedSession);
        }
    }

    private JPanel loginPanel() {
        JPanel panel = UI.glassPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));
        JPanel form = verticalForm();
        addFormItem(form, label("Masuk ke akun"), 8);
        addFormItem(form, label("Email"), 8);
        addFormItem(form, loginEmail, 8);
        addFormItem(form, label("Kata sandi"), 8);
        addFormItem(form, passwordFieldWithVisibility(loginPassword), 8);
        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(loginButton);
        actions.add(forgotPasswordButton);
        addFormItem(form, actions, 8);
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel verificationPanel() {
        JPanel panel = UI.glassPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(30, 32, 30, 32));
        JPanel content = verticalForm();
        addFormItem(content, label("Periksa kotak masuk Anda"), 8);
        verificationMessage.setForeground(UI.TEXT_MUTED);
        addFormItem(content, verificationMessage, 8);
        addFormItem(content, label("Masukkan kode 6 angka dari email verifikasi."), 8);
        addFormItem(content, verificationCode, 8);
        addFormItem(content, verificationActions(), 8);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel verificationActions() {
        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 8));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel secondaryActions = new JPanel(new GridLayout(1, 2, 8, 0));
        secondaryActions.setOpaque(false);
        secondaryActions.add(resendVerificationButton);
        secondaryActions.add(returnToLoginButton);
        actions.add(verifySignupButton);
        actions.add(secondaryActions);
        return actions;
    }

    private JPanel passwordResetPanel() {
        JPanel panel = UI.glassPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));
        JPanel form = verticalForm();
        resetPasswordMessage.setForeground(UI.TEXT_MUTED);
        addFormItem(form, label("Atur ulang kata sandi"), 8);
        JTextArea description = new JTextArea("Masukkan email akun untuk menerima kode 6 angka "
            + "dan mengatur kata sandi baru.");
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setFocusable(false);
        description.setOpaque(false);
        description.setForeground(UI.TEXT_LIGHT);
        description.setFont(new Font(UI.FONT, Font.PLAIN, 14));
        description.setPreferredSize(new Dimension(340, 40));
        addFormItem(form, description, 8);
        addFormItem(form, label("Email"), 8);
        addFormItem(form, resetPasswordEmail, 8);
        JPanel resetActions = new JPanel(new GridLayout(2, 1, 0, 8));
        resetActions.setOpaque(false);
        resetActions.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetActions.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            sendPasswordResetButton.getPreferredSize().height
                + cancelPasswordResetButton.getPreferredSize().height + 8));
        resetActions.add(sendPasswordResetButton);
        resetActions.add(cancelPasswordResetButton);
        addFormItem(form, resetActions, 8);
        resetPasswordCodeFields = verticalForm();
        addFormItem(resetPasswordCodeFields, label("Kode 6 angka dari email"), 6);
        addFormItem(resetPasswordCodeFields, resetPasswordCode, 6);
        verifyPasswordResetCodeButton.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            verifyPasswordResetCodeButton.getPreferredSize().height));
        addFormItem(resetPasswordCodeFields, verifyPasswordResetCodeButton, 6);
        resetPasswordFields = verticalForm();
        addFormItem(resetPasswordFields, wrappedLabel(
            "Kata sandi baru (8+ karakter, huruf besar-kecil, angka, simbol)"), 6);
        addFormItem(resetPasswordFields, passwordFieldWithVisibility(resetPasswordNew), 4);
        addFormItem(resetPasswordFields, resetPasswordStrengthHint, 6);
        addFormItem(resetPasswordFields, label("Ulangi kata sandi baru"), 6);
        addFormItem(resetPasswordFields, passwordFieldWithVisibility(resetPasswordConfirm), 4);
        addFormItem(resetPasswordFields, resetPasswordMatchHint, 6);
        addFormItem(resetPasswordFields, completePasswordResetButton, 6);
        passwordResetForm = form;
        addFormItem(form, resetPasswordMessage, 8);
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel registerPanel() {
        JPanel panel = UI.glassPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));
        JPanel form = verticalForm();
        addFormItem(form, label("Daftar akun UMKM"), 6);
        addFormItem(form, label("Nama"), 6);
        addFormItem(form, registerName, 6);
        addFormItem(form, label("Email"), 6);
        addFormItem(form, registerEmail, 6);
        addFormItem(form, registerEmailHint, 4);
        addFormItem(form, wrappedLabel("Kata sandi (8+ karakter, huruf besar-kecil, angka, simbol)"),
            6);
        addFormItem(form, passwordFieldWithVisibility(registerPassword), 6);
        addFormItem(form, passwordStrengthPanel(), 6);
        addFormItem(form, label("Ulangi kata sandi"), 6);
        addFormItem(form, passwordFieldWithVisibility(confirmPassword), 6);
        addFormItem(form, confirmPasswordHint, 4);
        addFormItem(form, registerButton, 6);
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private JPanel passwordFieldWithVisibility(JPasswordField passwordField) {
        PasswordEyeIcon eyeIcon = new PasswordEyeIcon();
        JButton toggle = new JButton(eyeIcon);
        toggle.setPreferredSize(new Dimension(36, 36));
        toggle.setBorderPainted(false);
        toggle.setContentAreaFilled(false);
        toggle.setFocusPainted(false);
        toggle.setOpaque(false);
        toggle.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        toggle.setToolTipText("Tampilkan kata sandi");
        toggle.getAccessibleContext().setAccessibleName("Tampilkan kata sandi");

        Dimension fieldSize = new Dimension(passwordField.getPreferredSize());
        fieldSize.height = Math.max(fieldSize.height, 42);
        passwordField.setPreferredSize(new Dimension(fieldSize));
        Insets margin = passwordField.getMargin();
        passwordField.setMargin(new Insets(margin.top, margin.left, margin.bottom,
            margin.right + toggle.getPreferredSize().width + 4));
        JPanel input = new JPanel(null) {
            @Override
            public void doLayout() {
                passwordField.setBounds(0, 0, getWidth(), getHeight());
                Dimension buttonSize = toggle.getPreferredSize();
                toggle.setBounds(getWidth() - buttonSize.width - 3,
                    (getHeight() - buttonSize.height) / 2,
                    buttonSize.width, buttonSize.height);
            }
        };
        input.setOpaque(false);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.add(passwordField);
        input.add(toggle);
        input.setComponentZOrder(toggle, 0);

        char echoCharacter = passwordField.getEchoChar();
        boolean[] visible = {false};
        toggle.addActionListener(event -> {
            visible[0] = !visible[0];
            passwordField.setEchoChar(visible[0] ? (char) 0 : echoCharacter);
            eyeIcon.setPasswordVisible(visible[0]);
            String accessibleName = visible[0]
                ? "Sembunyikan kata sandi" : "Tampilkan kata sandi";
            toggle.setToolTipText(accessibleName);
            toggle.getAccessibleContext().setAccessibleName(accessibleName);
            toggle.repaint();
        });

        input.setMinimumSize(new Dimension(0, fieldSize.height));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldSize.height));
        input.setPreferredSize(new Dimension(fieldSize));
        return input;
    }

    private static final class PasswordEyeIcon implements Icon {
        private boolean passwordVisible;

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        void setPasswordVisible(boolean visible) {
            passwordVisible = visible;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UI.TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));

            Path2D eye = new Path2D.Double();
            eye.moveTo(x + 1, y + 9);
            eye.quadTo(x + 9, y + 1, x + 17, y + 9);
            eye.quadTo(x + 9, y + 17, x + 1, y + 9);
            g2.draw(eye);
            if (passwordVisible) {
                g2.drawLine(x + 3, y + 15, x + 15, y + 3);
            } else {
                g2.fill(new Ellipse2D.Double(x + 7, y + 7, 4, 4));
            }
            g2.dispose();
        }
    }

    private JPanel verticalForm() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        return form;
    }

    private void addFormItem(JPanel form, JComponent component, int gap) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (component instanceof javax.swing.text.JTextComponent) {
            component.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        }
        form.add(component);
        form.add(Box.createVerticalStrut(gap));
    }

    private JPanel passwordStrengthPanel() {
        JPanel meter = new JPanel(new BorderLayout(0, 5));
        meter.setOpaque(false);
        passwordStrengthLabel.setForeground(UI.TEXT_MUTED);
        passwordStrengthLabel.setFont(new Font(UI.FONT, Font.BOLD, 12));
        passwordStrengthBar.setBorderPainted(false);
        passwordStrengthBar.setStringPainted(false);
        passwordStrengthBar.setPreferredSize(new Dimension(0, 9));
        passwordStrengthBar.setBackground(UI.GLASS_BORDER);
        passwordStrengthBar.setForeground(UI.ACCENT);
        JLabel requirements = label("Min. 8 karakter, huruf besar-kecil, angka, dan simbol.");
        requirements.setForeground(UI.TEXT_MUTED);
        requirements.setFont(new Font(UI.FONT, Font.PLAIN, 11));

        JPanel barAndRequirements = new JPanel(new BorderLayout(0, 5));
        barAndRequirements.setOpaque(false);
        barAndRequirements.add(passwordStrengthBar, BorderLayout.NORTH);
        barAndRequirements.add(requirements, BorderLayout.SOUTH);
        meter.add(passwordStrengthLabel, BorderLayout.NORTH);
        meter.add(barAndRequirements, BorderLayout.CENTER);
        return meter;
    }

    private void updatePasswordStrength() {
        char[] password = registerPassword.getPassword();
        int score = passwordCriteriaScore(password);
        java.util.Arrays.fill(password, '\0');

        passwordStrengthBar.setValue(score);
        if (score == 0) {
            passwordStrengthLabel.setText("Kekuatan kata sandi: Belum diisi");
            passwordStrengthBar.setForeground(UI.GLASS_BORDER);
        } else {
            String level = passwordStrengthLevel(score);
            passwordStrengthLabel.setText("Kekuatan kata sandi: " + level
                + " (" + score + "/5 syarat)");
            passwordStrengthBar.setForeground(score <= 2 ? UI.ACCENT
                : score == 5 ? UI.GREEN : UI.AMBER);
        }
    }

    private void updatePasswordMatchIndicator() {
        char[] password = registerPassword.getPassword();
        char[] confirmation = confirmPassword.getPassword();
        try {
            if (confirmation.length == 0) {
                confirmPasswordHint.setText("Ulangi kata sandi untuk memeriksa kecocokan");
                confirmPasswordHint.setForeground(UI.TEXT_MUTED);
            } else if (passwordsMatch(password, confirmation)) {
                confirmPasswordHint.setText("Kata sandi cocok");
                confirmPasswordHint.setForeground(UI.GREEN);
            } else {
                confirmPasswordHint.setText("Kata sandi belum cocok");
                confirmPasswordHint.setForeground(UI.RED);
            }
        } finally {
            java.util.Arrays.fill(password, '\0');
            java.util.Arrays.fill(confirmation, '\0');
        }
    }

    private void updateResetPasswordIndicators() {
        char[] password = resetPasswordNew.getPassword();
        char[] confirmation = resetPasswordConfirm.getPassword();
        try {
            int score = passwordCriteriaScore(password);
            resetPasswordStrengthHint.setText(score == 0
                ? "Gunakan 8+ karakter: huruf besar-kecil, angka, dan simbol."
                : "Kekuatan kata sandi: " + passwordStrengthLevel(score)
                    + " (" + score + "/5 syarat)");
            resetPasswordStrengthHint.setForeground(score == 5 ? UI.GREEN
                : score <= 2 ? UI.RED : UI.AMBER);
            if (confirmation.length == 0) {
                resetPasswordMatchHint.setText("Ulangi kata sandi baru untuk memeriksa kecocokan.");
                resetPasswordMatchHint.setForeground(UI.TEXT_MUTED);
            } else if (passwordsMatch(password, confirmation)) {
                resetPasswordMatchHint.setText("Kata sandi baru cocok.");
                resetPasswordMatchHint.setForeground(UI.GREEN);
            } else {
                resetPasswordMatchHint.setText("Kata sandi baru belum cocok.");
                resetPasswordMatchHint.setForeground(UI.RED);
            }
        } finally {
            java.util.Arrays.fill(password, '\0');
            java.util.Arrays.fill(confirmation, '\0');
        }
    }

    private void updateEmailFormatIndicator() {
        String email = registerEmail.getText().trim();
        if (email.isEmpty()) {
            registerEmailHint.setText("Gunakan format nama@domain.com");
            registerEmailHint.setForeground(UI.TEXT_MUTED);
        } else if (isValidEmail(email)) {
            registerEmailHint.setText("Format email sesuai");
            registerEmailHint.setForeground(UI.GREEN);
        } else {
            registerEmailHint.setText("Format email belum sesuai, contoh: nama@domain.com");
            registerEmailHint.setForeground(UI.RED);
        }
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UI.TEXT_LIGHT);
        return label;
    }

    private JLabel wrappedLabel(String text) {
        JLabel label = UI.htmlLabel("<html><div style='width:340px'>" + text
            + "</div></html>");
        label.setForeground(UI.TEXT_LIGHT);
        return label;
    }

    private void signIn() {
        final String email = loginEmail.getText().trim();
        final char[] enteredPassword = loginPassword.getPassword();
        if (!isValidEmail(email) || enteredPassword.length == 0) {
            java.util.Arrays.fill(enteredPassword, '\0');
            JOptionPane.showMessageDialog(this, "Masukkan format email yang valid dan kata sandi.");
            return;
        }
        setBusy(true);
        new SwingWorker<AuthSession, Void>() {
            @Override
            protected AuthSession doInBackground() throws Exception {
                return client.signIn(email, new String(enteredPassword));
            }

            @Override
            protected void done() {
                java.util.Arrays.fill(enteredPassword, '\0');
                try {
                    openAccount(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void signUp() {
        final String name = registerName.getText().trim();
        final String email = registerEmail.getText().trim();
        final char[] enteredPassword = registerPassword.getPassword();
        char[] repeatedPassword = confirmPassword.getPassword();
        boolean matches = java.util.Arrays.equals(enteredPassword, repeatedPassword);
        java.util.Arrays.fill(repeatedPassword, '\0');
        if (name.isEmpty() || !isValidEmail(email) || !isStrongPassword(enteredPassword)
                || !matches) {
            java.util.Arrays.fill(enteredPassword, '\0');
            JOptionPane.showMessageDialog(this,
                "Periksa nama dan format email. Kata sandi harus memiliki minimal 8 karakter, "
                    + "huruf besar, huruf kecil, angka, dan simbol; konfirmasi juga harus sama.");
            return;
        }
        setBusy(true);
        new SwingWorker<AuthSession, Void>() {
            @Override
            protected AuthSession doInBackground() throws Exception {
                return client.signUp(name, email, new String(enteredPassword));
            }

            @Override
            protected void done() {
                java.util.Arrays.fill(enteredPassword, '\0');
                setBusy(false);
                try {
                    AuthSession session = get();
                    if (session != null && session.emailVerified) {
                        loginEmail.setText(email);
                        showLogin();
                        JOptionPane.showMessageDialog(AuthFrame.this,
                            "Email akun sudah terverifikasi. Silakan masuk.");
                    } else {
                        showVerification(email);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (registrationMayHaveCompleted(cause)) {
                        showVerification(email);
                        verificationMessage.setText("<html><div style='text-align:center'>"
                            + "Pendaftaran belum dapat dipastikan selesai. Akun mungkin sudah "
                            + "tercatat. Periksa email dan folder spam. Jika belum ada kode, gunakan "
                            + "Kirim ulang email.</div></html>");
                        JOptionPane.showMessageDialog(AuthFrame.this,
                            "Pendaftaran belum dapat dipastikan selesai. Jangan mendaftar ulang "
                                + "dulu karena akun mungkin sudah tercatat. Periksa email dan "
                                + "folder spam, atau kirim ulang kode verifikasi.",
                            "Pendaftaran belum terkonfirmasi", JOptionPane.WARNING_MESSAGE);
                    } else {
                        showSignupError(cause, email);
                    }
                }
            }
        }.execute();
    }

    private void sendPasswordReset() {
        if (busy || resetCodeSecondsRemaining > 0) return;
        final String email = resetPasswordEmail.getText().trim();
        if (!isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "Masukkan format email akun yang valid.",
                "Format email", JOptionPane.WARNING_MESSAGE);
            return;
        }
        resetPasswordMessage.setText("");
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.sendPasswordReset(email);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    resetPasswordCode.setText("");
                    pendingPasswordResetSession = null;
                    passwordResetForm.remove(resetPasswordFields);
                    if (resetPasswordCodeFields.getParent() == null) {
                        int messageIndex = passwordResetForm.getComponentZOrder(
                            resetPasswordMessage);
                        passwordResetForm.add(resetPasswordCodeFields, messageIndex);
                    }
                    startResetCodeCooldown();
                    resetPasswordMessage.setText("<html><div style='text-align:center'>"
                        + "Jika alamat email terdaftar, periksa kotak masuk dan folder spam "
                        + "untuk kode pemulihan 6 angka. Kolom kata sandi baru akan muncul "
                        + "setelah kode OTP berhasil diverifikasi.</div></html>");
                    revalidate();
                    repaint();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void verifyPasswordResetCode() {
        final String email = resetPasswordEmail.getText().trim();
        final String token = resetPasswordCode.getText().trim();
        if (!isValidEmail(email) || !isSixDigitCode(token)) {
            JOptionPane.showMessageDialog(this, "Masukkan email valid dan kode OTP 6 angka.",
                "Verifikasi kode", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);
        new SwingWorker<AuthSession, Void>() {
            @Override
            protected AuthSession doInBackground() throws Exception {
                return client.verifyEmailOtp(email, token, "recovery");
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    pendingPasswordResetSession = get();
                    resetPasswordCode.setText("");
                    if (resetPasswordCodeFields.getParent() != null) {
                        passwordResetForm.remove(resetPasswordCodeFields);
                    }
                    if (resetPasswordFields.getParent() == null) {
                        int messageIndex = passwordResetForm.getComponentZOrder(
                            resetPasswordMessage);
                        passwordResetForm.add(resetPasswordFields, messageIndex);
                    }
                    resetPasswordMessage.setText("Email terverifikasi. Silakan buat kata sandi baru.");
                    revalidate();
                    repaint();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void completePasswordReset() {
        if (pendingPasswordResetSession == null) {
            JOptionPane.showMessageDialog(this, "Verifikasi kode OTP terlebih dahulu.");
            return;
        }
        char[] enteredPassword = resetPasswordNew.getPassword();
        char[] repeatedPassword = resetPasswordConfirm.getPassword();
        boolean matches = java.util.Arrays.equals(enteredPassword, repeatedPassword);
        java.util.Arrays.fill(repeatedPassword, '\0');
        if (!isStrongPassword(enteredPassword) || !matches) {
            java.util.Arrays.fill(enteredPassword, '\0');
            JOptionPane.showMessageDialog(this,
                "Kata sandi harus memiliki minimal 8 karakter, huruf besar, huruf kecil, angka, "
                    + "dan simbol; konfirmasi juga harus sama.");
            return;
        }
        final String newPassword = new String(enteredPassword);
        java.util.Arrays.fill(enteredPassword, '\0');
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.changePassword(pendingPasswordResetSession, newPassword);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    resetPasswordCode.setText("");
                    resetPasswordNew.setText("");
                    resetPasswordConfirm.setText("");
                    pendingPasswordResetSession = null;
                    passwordResetForm.remove(resetPasswordCodeFields);
                    passwordResetForm.remove(resetPasswordFields);
                    resetPasswordMessage.setText("Kata sandi berhasil diubah. Silakan masuk.");
                    revalidate();
                    repaint();
                    showLogin();
                    JOptionPane.showMessageDialog(AuthFrame.this,
                        "Kata sandi berhasil diubah. Silakan masuk dengan kata sandi baru.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void verifySignup() {
        final String token = verificationCode.getText().trim();
        if (pendingVerificationEmail == null || !isSixDigitCode(token)) {
            JOptionPane.showMessageDialog(this, "Masukkan kode verifikasi 6 angka dari email.");
            return;
        }
        setBusy(true);
        new SwingWorker<AuthSession, Void>() {
            @Override
            protected AuthSession doInBackground() throws Exception {
                return client.verifyEmailOtp(pendingVerificationEmail, token, "email");
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    openAccount(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void resendVerification() {
        if (pendingVerificationEmail == null || resendSecondsRemaining > 0) return;
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                client.resendSignupVerification(pendingVerificationEmail);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    startResendCooldown();
                    JOptionPane.showMessageDialog(AuthFrame.this,
                        "Permintaan kode verifikasi telah diproses. Periksa kotak masuk dan "
                            + "folder spam. Jika belum diterima, coba lagi beberapa saat.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void showVerification(String email) {
        pendingVerificationEmail = email;
        verificationCode.setText("");
        startResendCooldown();
        verificationMessage.setText("<html><div style='text-align:center'>"
            + "Periksa kotak masuk dan folder spam untuk kode verifikasi ke <b>" + email
            + "</b>. Jika belum diterima, pilih Kirim ulang email.</div></html>");
        showCard("verification");
        tabs.setVisible(false);
    }

    private void showLogin() {
        pendingPasswordResetSession = null;
        stopResendCooldown();
        showCard("login");
        tabs.setVisible(true);
    }

    private void startResendCooldown() {
        if (resendCooldownTimer != null) {
            resendCooldownTimer.stop();
        }
        resendSecondsRemaining = 60;
        updateResendButton();
        resendCooldownTimer = new Timer(1000, event -> {
            resendSecondsRemaining--;
            updateResendButton();
            if (resendSecondsRemaining <= 0) {
                resendCooldownTimer.stop();
            }
        });
        resendCooldownTimer.start();
    }

    private void stopResendCooldown() {
        if (resendCooldownTimer != null) {
            resendCooldownTimer.stop();
            resendCooldownTimer = null;
        }
        resendSecondsRemaining = 0;
        updateResendButton();
    }

    private void updateResendButton() {
        resendVerificationButton.setText(resendSecondsRemaining > 0
            ? "Kirim ulang email (" + resendSecondsRemaining + " detik)"
            : "Kirim ulang email");
        resendVerificationButton.setEnabled(!busy && resendSecondsRemaining == 0);
    }

    private void startResetCodeCooldown() {
        if (resetCodeCooldownTimer != null) {
            resetCodeCooldownTimer.stop();
        }
        resetCodeSecondsRemaining = 60;
        updateResetCodeButton();
        resetCodeCooldownTimer = new Timer(1000, event -> {
            resetCodeSecondsRemaining--;
            updateResetCodeButton();
            if (resetCodeSecondsRemaining <= 0) {
                resetCodeCooldownTimer.stop();
            }
        });
        resetCodeCooldownTimer.start();
    }

    private void updateResetCodeButton() {
        sendPasswordResetButton.setText(resetCodeButtonText(resetCodeSecondsRemaining));
        sendPasswordResetButton.setEnabled(!busy && resetCodeSecondsRemaining == 0);
    }

    static String resetCodeButtonText(int secondsRemaining) {
        return secondsRemaining > 0
            ? "Kirim Kode Reset (" + secondsRemaining + " detik)"
            : "Kirim Kode Reset";
    }

    private void showPasswordReset() {
        resetPasswordEmail.setText("");
        resetPasswordCode.setText("");
        resetPasswordNew.setText("");
        resetPasswordConfirm.setText("");
        pendingPasswordResetSession = null;
        passwordResetForm.remove(resetPasswordCodeFields);
        passwordResetForm.remove(resetPasswordFields);
        resetPasswordMessage.setText("");
        showCard("password-reset");
        tabs.setVisible(false);
    }

    private void showCard(String name) {
        cards.show(cardPanel, name);
        // Gerakan singkat membuat perpindahan Masuk, Daftar, dan pemulihan terasa jelas.
        final int startX = 18;
        final int baseY = cardPanel.getY();
        cardPanel.setLocation(startX, baseY);
        final long started = System.currentTimeMillis();
        new Timer(15, event -> {
            double progress = Math.min(1D, (System.currentTimeMillis() - started) / 180D);
            double eased = 1D - Math.pow(1D - progress, 3D);
            cardPanel.setLocation((int) Math.round(startX * (1D - eased)), baseY);
            if (progress >= 1D) ((Timer) event.getSource()).stop();
            cardPanel.repaint();
        }).start();
        cardPanel.revalidate();
        cardPanel.repaint();
    }

    static boolean isValidEmail(String email) {
        if (email == null || email.length() > 254 || !email.matches(EMAIL_PATTERN)
                || email.indexOf("..") >= 0) {
            return false;
        }
        int at = email.indexOf('@');
        return at > 0 && email.charAt(0) != '.' && email.charAt(at - 1) != '.';
    }

    private static boolean isStrongPassword(char[] password) {
        return passwordCriteriaScore(password) == 5;
    }

    static int passwordCriteriaScore(char[] password) {
        boolean minimumLength = password.length >= 8;
        boolean uppercase = false;
        boolean lowercase = false;
        boolean digit = false;
        boolean symbol = false;
        for (char character : password) {
            uppercase |= Character.isUpperCase(character);
            lowercase |= Character.isLowerCase(character);
            digit |= Character.isDigit(character);
            symbol |= !Character.isLetterOrDigit(character) && !Character.isWhitespace(character);
        }
        int score = 0;
        if (minimumLength) score++;
        if (uppercase) score++;
        if (lowercase) score++;
        if (digit) score++;
        if (symbol) score++;
        return score;
    }

    static String passwordStrengthLevel(int score) {
        if (score <= 1) return "Sangat lemah";
        if (score == 2) return "Lemah";
        if (score < 5) return "Kuat";
        return "Sangat kuat";
    }

    private static boolean isSixDigitCode(String code) {
        return code != null && code.matches("[0-9]{6}");
    }

    static boolean passwordsMatch(char[] password, char[] confirmation) {
        return confirmation != null && confirmation.length > 0
            && java.util.Arrays.equals(password, confirmation);
    }

    private static boolean registrationMayHaveCompleted(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof java.net.SocketTimeoutException) return true;
            if (cause instanceof SupabaseClient.SupabaseApiException
                    && ((SupabaseClient.SupabaseApiException) cause).getHttpStatus() >= 500) {
                return true;
            }
            String message = cause.getMessage();
            if (message != null) {
                String normalized = message.toLowerCase(java.util.Locale.ROOT);
                if (message.contains("HTTP 504") || normalized.contains("gateway timeout")
                        || normalized.contains("melewati batas waktu saat mendaftar")
                        || normalized.contains("error sending confirmation email")
                        || normalized.contains("failed to send confirmation email")
                        || normalized.contains("unable to send confirmation email")) {
                    return true;
                }
            }
        }
        return false;
    }

    private void openAccount(final AuthSession session) {
        setBusy(true);
        new SwingWorker<AccountData, Void>() {
            @Override
            protected AccountData doInBackground() throws Exception {
                AccountData account = new AccountData();
                account.user = client.getProfile(session);
                if (!account.user.active) {
                    throw new java.io.IOException("Akun ini sedang dinonaktifkan.");
                }
                if ("umkm".equals(account.user.role)) {
                    account.workspace = client.loadWorkspace(session);
                } else if (!"super_admin".equals(account.user.role)) {
                    throw new java.io.IOException("Role akun tidak dikenali.");
                }
                return account;
            }

            @Override
            protected void done() {
                try {
                    AccountData account = get();
                    try {
                        AuthSessionStore.save(session);
                    } catch (java.io.IOException ex) {
                        JOptionPane.showMessageDialog(AuthFrame.this,
                            "Login berhasil, tetapi sesi tidak dapat disimpan untuk dibuka "
                                + "kembali otomatis: " + ex.getMessage(),
                            "Sesi tidak tersimpan", JOptionPane.WARNING_MESSAGE);
                    }
                    JFrame next = "super_admin".equals(account.user.role)
                        ? new AdminFrame(client, session, account.user)
                        : new MainFrame(client, session, account.user, account.workspace);
                    next.setVisible(true);
                    dispose();
                    dismissStartupLoading();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false);
                    showError(ex);
                    showLoginAfterStartupRestore();
                } catch (ExecutionException ex) {
                    setBusy(false);
                    showError(ex.getCause());
                    showLoginAfterStartupRestore();
                }
            }
        }.execute();
    }

    void restoreSavedSessionFromStartup() {
        restoreSavedSession();
    }

    private void restoreSavedSession() {
        final String refreshToken;
        try {
            refreshToken = AuthSessionStore.loadRefreshToken();
        } catch (java.io.IOException ex) {
            showError(ex);
            showLoginAfterStartupRestore();
            return;
        }
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            showLoginAfterStartupRestore();
            return;
        }

        setBusy(true);
        loginButton.setText("Memulihkan sesi...");
        new SwingWorker<AuthSession, Void>() {
            @Override
            protected AuthSession doInBackground() throws Exception {
                return client.refreshSession(refreshToken);
            }

            @Override
            protected void done() {
                setBusy(false);
                loginButton.setText("Masuk");
                try {
                    AuthSession restored = get();
                    try {
                        AuthSessionStore.save(restored);
                    } catch (java.io.IOException ex) {
                        JOptionPane.showMessageDialog(AuthFrame.this,
                            "Sesi berhasil dipulihkan, tetapi token terbaru tidak dapat "
                                + "disimpan untuk penggunaan berikutnya: " + ex.getMessage(),
                            "Sesi tidak tersimpan", JOptionPane.WARNING_MESSAGE);
                    }
                    openAccount(restored);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(ex);
                    showLoginAfterStartupRestore();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    if (cause instanceof SupabaseClient.SupabaseApiException) {
                        int status = ((SupabaseClient.SupabaseApiException) cause)
                            .getHttpStatus();
                        if (status == 400 || status == 401 || status == 403) {
                            try {
                                AuthSessionStore.clear();
                            } catch (java.io.IOException clearError) {
                                cause = new java.io.IOException(
                                    (cause.getMessage() == null ? "Sesi tidak valid." :
                                        cause.getMessage())
                                        + "\nSesi tersimpan juga tidak dapat dihapus: "
                                        + clearError.getMessage(), cause);
                            }
                        }
                    }
                    showError(cause);
                    showLoginAfterStartupRestore();
                }
            }
        }.execute();
    }

    private void showLoginAfterStartupRestore() {
        if (startupLoadingDismissed == null) return;
        setVisible(true);
        dismissStartupLoading();
    }

    private void dismissStartupLoading() {
        if (startupLoadingDismissed != null) startupLoadingDismissed.run();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        loginButton.setEnabled(!busy);
        registerButton.setEnabled(!busy);
        forgotPasswordButton.setEnabled(!busy);
        updateResetCodeButton();
        verifyPasswordResetCodeButton.setEnabled(!busy);
        completePasswordResetButton.setEnabled(!busy);
        cancelPasswordResetButton.setEnabled(!busy);
        verifySignupButton.setEnabled(!busy);
        updateResendButton();
        returnToLoginButton.setEnabled(!busy);
        showLoginButton.setEnabled(!busy);
        showRegisterButton.setEnabled(!busy);
        setCursor(busy ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR)
            : java.awt.Cursor.getDefaultCursor());
    }

    private void showError(Throwable error) {
        setBusy(false);
        JOptionPane.showMessageDialog(this, userFacingErrorMessage(error), "Permintaan gagal",
            JOptionPane.ERROR_MESSAGE);
    }

    private void showSignupError(Throwable error, String email) {
        setBusy(false);
        Object[] options = {"Masukkan OTP", "Tutup"};
        String message = userFacingErrorMessage(error)
            + "\n\nJika OTP sudah masuk ke email ini, pilih Masukkan OTP untuk melanjutkan "
            + "verifikasi tanpa mendaftar ulang.";
        int choice = JOptionPane.showOptionDialog(this, message, "Pendaftaran belum terkonfirmasi",
            JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            showVerification(email);
            verificationMessage.setText("<html><div style='text-align:center'>"
                + "Masukkan kode OTP yang dikirim ke <b>" + email
                + "</b>. Gunakan kode terbaru yang diterima.</div></html>");
        }
    }

    static String userFacingErrorMessage(Throwable error) {
        if (error == null) {
            return "Terjadi kendala saat memproses permintaan. Coba lagi beberapa saat.";
        }
        SupabaseClient.SupabaseApiException apiError = null;
        StringBuilder details = new StringBuilder();
        boolean timedOut = false;
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (apiError == null && cause instanceof SupabaseClient.SupabaseApiException) {
                apiError = (SupabaseClient.SupabaseApiException) cause;
            }
            if (cause instanceof SocketTimeoutException) timedOut = true;
            if (cause.getMessage() != null) {
                if (details.length() > 0) details.append(' ');
                details.append(cause.getMessage());
            }
        }
        String normalized = details.toString().toLowerCase(Locale.ROOT);
        if (normalized.contains("akun ini sedang dinonaktifkan")) {
            return "Akun ini sedang dinonaktifkan.";
        }
        if (normalized.contains("invalid login credentials")
                || normalized.contains("invalid_credentials")) {
            return "Email atau kata sandi tidak sesuai.";
        }
        if (normalized.contains("email not confirmed")
                || normalized.contains("email_not_confirmed")
                || normalized.contains("verifikasi email terlebih dahulu")) {
            return "Verifikasi email terlebih dahulu sebelum masuk.";
        }
        if (normalized.contains("weak_password") || normalized.contains("password is too weak")) {
            return "Kata sandi belum memenuhi syarat. Gunakan minimal 8 karakter, huruf besar, "
                + "huruf kecil, angka, dan simbol.";
        }
        if (normalized.contains("already registered")
                || normalized.contains("user_already_exists")) {
            return "Email sudah terdaftar. Silakan masuk atau gunakan Lupa kata sandi.";
        }
        if (normalized.contains("error sending confirmation email")
                || normalized.contains("failed to send confirmation email")
                || normalized.contains("unable to send confirmation email")) {
            return "Layanan email verifikasi sedang bermasalah. Coba lagi beberapa saat atau "
                + "hubungi administrator.";
        }
        if (normalized.contains("database error saving new user")
                || normalized.contains("database error creating new user")) {
            return "Layanan pendaftaran sedang bermasalah. Coba lagi beberapa saat atau "
                + "hubungi administrator.";
        }
        if ((normalized.contains("otp") || normalized.contains("token"))
                && (normalized.contains("invalid") || normalized.contains("expired"))) {
            return "Kode tidak valid atau sudah kedaluwarsa. Periksa kode dan coba lagi.";
        }
        if (apiError != null) {
            int status = apiError.getHttpStatus();
            if (status == 401) {
                return "Autentikasi ditolak. Periksa konfigurasi aplikasi atau hubungi "
                    + "administrator.";
            }
            if (status == 403) {
                return "Permintaan ditolak oleh layanan autentikasi. Hubungi administrator.";
            }
            if (status == 422) {
                return "Data yang dikirim tidak memenuhi persyaratan. Periksa email dan kata sandi.";
            }
            if (status == 502 || status == 503) {
                return "Layanan autentikasi atau pengiriman email sementara tidak tersedia. "
                    + "Coba lagi beberapa saat.";
            }
            if (status >= 500) {
                return "Layanan autentikasi sedang bermasalah. Coba lagi beberapa saat atau "
                    + "hubungi administrator.";
            }
            if (status == 400) {
                return "Permintaan tidak valid atau kode sudah kedaluwarsa. Periksa kembali "
                    + "data lalu coba lagi.";
            }
        }
        if (normalized.contains("rate limit") || normalized.contains("too many requests")
                || normalized.contains("http 429")) {
            return "Terlalu banyak percobaan. Tunggu beberapa saat sebelum mencoba lagi.";
        }
        if (timedOut || normalized.contains("timeout") || normalized.contains("timed out")
                || normalized.contains("melewati batas waktu")) {
            return "Koneksi sedang lambat. Periksa internet dan coba lagi beberapa saat.";
        }
        if (normalized.contains("supabase mengembalikan http 5")) {
            return "Layanan pendaftaran sedang bermasalah. Coba lagi beberapa saat atau "
                + "hubungi administrator.";
        }
        if (normalized.contains("supabase mengembalikan http")) {
            return "Permintaan tidak dapat diproses. Periksa kembali data dan coba lagi.";
        }
        return "Terjadi kendala saat memproses permintaan. Periksa koneksi internet dan "
            + "coba lagi. Jika masalah berlanjut, hubungi administrator.";
    }

    private static class AccountData {
        AppUser user;
        WorkspaceData workspace;
    }
}
