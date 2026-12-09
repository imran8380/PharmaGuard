package pharmaguard;

import pharmaguard.GlassUiComponents.GlassPanel;
import pharmaguard.GlassUiComponents.IosCornerButton;
import pharmaguard.GlassUiComponents.LiquidBgPanel;
import pharmaguard.GlassUiComponents.LiquidGlassPillButton;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class LoginFrame extends JFrame {
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JCheckBox chkShowPassword;
    private JCheckBox chkRememberDevice;
    private JLabel lblRoleAccessNote;
    private String selectedRoleFilter = "ADMIN";

    private static final Color ROYAL_BLUE_TOP = new Color(59, 130, 246);
    private static final Color ROYAL_BLUE_BOT = new Color(37, 99, 235);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_SOFT = new Color(203, 213, 225);

    private static final Color DARK_BG_TOP = new Color(10, 10, 12);
    private static final Color DARK_CARD_TOP = new Color(26, 26, 31, 248);
    private static final Color DARK_CARD_BOT = new Color(18, 18, 22, 244);
    private static final Color DARK_INPUT_BG = new Color(22, 22, 27);
    private static final Color DARK_BORDER = new Color(255, 255, 255, 38);
    private static final Color DARK_TEXT = new Color(244, 244, 246);
    private static final Color DARK_MUTED = new Color(161, 161, 170);

    public LoginFrame() {
        setTitle("PharmaGuard - Sign In");
        setSize(1160, 700);
        setMinimumSize(new Dimension(980, 620));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        buildFrameContent();
    }

    private void buildFrameContent() {
        String prevUser = (txtUsername != null) ? txtUsername.getText() : "";
        String prevPass = (txtPassword != null) ? new String(txtPassword.getPassword()) : "";
        boolean prevShowPass = (chkShowPassword != null) && chkShowPassword.isSelected();
        boolean prevRemember = (chkRememberDevice != null) && chkRememberDevice.isSelected();

        boolean dark = ThemeManager.isDarkMode();

        LiquidBgPanel outerBg = new LiquidBgPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (ThemeManager.isDarkMode()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(new Color(DARK_BG_TOP.getRed(), DARK_BG_TOP.getGreen(), DARK_BG_TOP.getBlue(), 238));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.dispose();
                }
            }
        };
        outerBg.setLayout(new BorderLayout(0, 10));
        outerBg.setBorder(new EmptyBorder(18, 26, 22, 26));
        setContentPane(outerBg);

        // Top-right Dark Mode / Light Mode pill button (matching Search pill style)
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);

        LiquidGlassPillButton btnThemeMode = new LiquidGlassPillButton(
                dark ? "Light Mode" : "Dark Mode",
                dark ? ThemeManager.surfaceSubtle() : new Color(232, 237, 244, 235),
                dark ? new Color(37, 99, 235, 165) : new Color(214, 222, 234, 245),
                ThemeManager.textPrimary()
        );
        btnThemeMode.addActionListener(e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            buildFrameContent();
        });
        topBar.add(btnThemeMode);

        // Main card with clean rounded corner clipping to prevent bottom-right corner bleed
        JPanel mainCard = new JPanel(new GridLayout(1, 2, 0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                int w = getWidth();
                int h = getHeight();
                int arc = 24;
                boolean isDarkNow = ThemeManager.isDarkMode();

                RoundRectangle2D cardShape = new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, arc, arc);

                Color topCol = isDarkNow ? DARK_CARD_TOP : new Color(255, 255, 255, 250);
                Color botCol = isDarkNow ? DARK_CARD_BOT : new Color(248, 250, 252, 244);

                g2.setClip(cardShape);
                g2.setPaint(new GradientPaint(0, 0, topCol, 0, h, botCol));
                g2.fillRect(0, 0, w, h);
                g2.setClip(null);

                g2.setColor(isDarkNow ? DARK_BORDER : new Color(203, 213, 225, 190));
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(cardShape);

                g2.dispose();
            }
        };
        mainCard.setOpaque(false);

        mainCard.add(createLeftIllustrationPanel());
        mainCard.add(createRightLoginPanel());

        outerBg.add(topBar, BorderLayout.NORTH);
        outerBg.add(mainCard, BorderLayout.CENTER);

        if (!prevUser.isEmpty()) txtUsername.setText(prevUser);
        if (!prevPass.isEmpty()) txtPassword.setText(prevPass);
        chkShowPassword.setSelected(prevShowPass);
        txtPassword.setEchoChar(prevShowPass ? (char) 0 : '•');
        chkRememberDevice.setSelected(prevRemember);

        revalidate();
        repaint();
    }

    // ==================== LEFT PANEL ====================
    private JPanel createLeftIllustrationPanel() {
        boolean dark = ThemeManager.isDarkMode();

        JPanel left = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D leftShape = new RoundRectangle2D.Float(0, 0, w, h, 24, 24);
                g2.setClip(leftShape);

                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(22, 24, 30, 235), w, h, new Color(15, 17, 22, 242)));
                } else {
                    g2.setPaint(new GradientPaint(0, 0, new Color(224, 242, 254, 230), w, h, new Color(239, 246, 255, 240)));
                }
                g2.fillRect(0, 0, w, h);

                g2.setColor(new Color(59, 130, 246, 30));
                g2.fillOval(-50, -50, 210, 210);
                g2.fillOval(w - 150, h - 150, 210, 210);

                g2.setClip(null);
                g2.dispose();
            }
        };
        left.setOpaque(false);
        left.setBorder(new EmptyBorder(34, 36, 28, 32));

        JPanel headerText = new JPanel();
        headerText.setOpaque(false);
        headerText.setLayout(new BoxLayout(headerText, BoxLayout.Y_AXIS));

        JLabel lblLine1 = new JLabel("Smart FEFO Inventory &");
        lblLine1.setFont(new Font("Segoe UI", Font.BOLD, 25));
        lblLine1.setForeground(dark ? new Color(147, 197, 253) : ROYAL_BLUE_BOT);
        lblLine1.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblLine2 = new JLabel("Expiry Control for Pharmacies!");
        lblLine2.setFont(new Font("Segoe UI", Font.BOLD, 25));
        lblLine2.setForeground(dark ? DARK_TEXT : TEXT_DARK);
        lblLine2.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Dispense earliest-expiring stock first, prevent expired sales, and log every invoice.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSub.setForeground(dark ? DARK_MUTED : TEXT_MUTED);
        lblSub.setBorder(new EmptyBorder(8, 0, 0, 0));
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        headerText.add(lblLine1);
        headerText.add(lblLine2);
        headerText.add(lblSub);

        PharmacyVectorIllustration illustration = new PharmacyVectorIllustration();

        JLabel lblFooterNote = new JLabel("3NF Relational Database  •  Admin & Salesman Access Control");
        lblFooterNote.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFooterNote.setForeground(dark ? new Color(147, 197, 253) : new Color(30, 58, 138));

        left.add(headerText, BorderLayout.NORTH);
        left.add(illustration, BorderLayout.CENTER);
        left.add(lblFooterNote, BorderLayout.SOUTH);

        return left;
    }

    // ==================== RIGHT PANEL ====================
    private JPanel createRightLoginPanel() {
        boolean dark = ThemeManager.isDarkMode();

        JPanel outerRight = new JPanel(new GridBagLayout());
        outerRight.setOpaque(false);
        outerRight.setBorder(new EmptyBorder(20, 36, 20, 36));

        JPanel formCol = new JPanel();
        formCol.setOpaque(false);
        formCol.setLayout(new BoxLayout(formCol, BoxLayout.Y_AXIS));
        formCol.setMaximumSize(new Dimension(440, Integer.MAX_VALUE));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel logoBadge = new JLabel("P", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ROYAL_BLUE_TOP, getWidth(), getHeight(), ROYAL_BLUE_BOT));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logoBadge.setPreferredSize(new Dimension(28, 28));
        logoBadge.setFont(new Font("Segoe UI", Font.BOLD, 14));
        logoBadge.setForeground(Color.WHITE);

        JLabel lblBrand = new JLabel("PharmaGuard");
        lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblBrand.setForeground(dark ? DARK_TEXT : TEXT_DARK);

        brandRow.add(logoBadge);
        brandRow.add(lblBrand);

        JLabel lblWelcome = new JLabel("Welcome back!", SwingConstants.CENTER);
        lblWelcome.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblWelcome.setForeground(dark ? DARK_TEXT : TEXT_DARK);
        lblWelcome.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblWelcome.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel lblSubtitle = new JLabel("Sign in to continue your pharmacy shift", SwingConstants.CENTER);
        lblSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblSubtitle.setForeground(dark ? DARK_MUTED : TEXT_MUTED);
        lblSubtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblSubtitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JPanel roleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        roleRow.setOpaque(false);
        roleRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        roleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        String[][] roles = {
                {"ADMIN", "Admin"},
                {"SALESMAN", "Salesman"}
        };

        List<RoleChipButton> roleButtons = new ArrayList<>();
        for (String[] role : roles) {
            String roleKey = role[0];
            String roleLabel = role[1];
            RoleChipButton chip = new RoleChipButton(roleLabel, roleKey.equals(selectedRoleFilter));
            roleButtons.add(chip);
            chip.addActionListener(e -> {
                selectedRoleFilter = roleKey;
                for (RoleChipButton rb : roleButtons) {
                    rb.setSelectedChip(false);
                }
                chip.setSelectedChip(true);
                updateRoleAccessNote(roleKey);
            });
            roleRow.add(chip);
        }

        lblRoleAccessNote = new JLabel(getRoleDescription(selectedRoleFilter), SwingConstants.CENTER);
        lblRoleAccessNote.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRoleAccessNote.setForeground(dark ? new Color(147, 197, 253) : new Color(30, 58, 138));
        lblRoleAccessNote.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblRoleAccessNote.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        txtUsername = new JTextField();
        StyledInputBox userBox = new StyledInputBox(txtUsername, "Username or Email", false);
        userBox.setPreferredSize(new Dimension(420, 48));
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        userBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        txtPassword = new JPasswordField();
        StyledInputBox passBox = new StyledInputBox(txtPassword, "Enter your password", true);
        passBox.setPreferredSize(new Dimension(420, 48));
        passBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        passBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        chkShowPassword = new JCheckBox("Show password");
        chkShowPassword.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkShowPassword.setForeground(dark ? DARK_MUTED : TEXT_MUTED);
        chkShowPassword.setOpaque(false);
        chkShowPassword.setFocusPainted(false);
        chkShowPassword.setCursor(new Cursor(Cursor.HAND_CURSOR));
        chkShowPassword.addActionListener(e -> {
            if (chkShowPassword.isSelected()) {
                txtPassword.setEchoChar((char) 0);
            } else {
                txtPassword.setEchoChar('•');
            }
        });

        JLabel lblHelpHint = new JLabel("Role Access Info");
        lblHelpHint.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblHelpHint.setForeground(dark ? new Color(147, 197, 253) : ROYAL_BLUE_BOT);
        lblHelpHint.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblHelpHint.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JOptionPane.showMessageDialog(
                        LoginFrame.this,
                        "PharmaGuard Access Rules:\n" +
                                "• Admin: Full control — inventory, batches, suppliers, disposals, all sales & registered users.\n" +
                                "• Salesman: Can view FEFO stock priority, sell medicines, and check ONLY their own today's sales.",
                        "Role Access Rules",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        });

        JPanel optionsLine = new JPanel(new BorderLayout());
        optionsLine.setOpaque(false);
        optionsLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        optionsLine.setAlignmentX(Component.CENTER_ALIGNMENT);
        optionsLine.add(chkShowPassword, BorderLayout.WEST);
        optionsLine.add(lblHelpHint, BorderLayout.EAST);

        JPanel actionButtonsRow = new JPanel(new GridLayout(1, 2, 12, 0));
        actionButtonsRow.setOpaque(false);
        actionButtonsRow.setPreferredSize(new Dimension(420, 48));
        actionButtonsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        actionButtonsRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        IosCornerButton btnSignIn = new IosCornerButton(
                "Sign In",
                8f,
                ROYAL_BLUE_TOP,
                ROYAL_BLUE_BOT,
                Color.WHITE
        );
        btnSignIn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnSignIn.addActionListener(e -> attemptLogin());

        IosCornerButton btnCreateNewAccount = new IosCornerButton(
                "Create New Account",
                8f,
                dark ? new Color(36, 36, 44) : new Color(239, 246, 255),
                dark ? new Color(48, 48, 58) : new Color(219, 234, 254),
                dark ? new Color(147, 197, 253) : ROYAL_BLUE_BOT
        );
        btnCreateNewAccount.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCreateNewAccount.addActionListener(e -> openSignUpDialog());

        actionButtonsRow.add(btnSignIn);
        actionButtonsRow.add(btnCreateNewAccount);

        txtUsername.addActionListener(e -> attemptLogin());
        txtPassword.addActionListener(e -> attemptLogin());

        JPanel rememberRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        rememberRow.setOpaque(false);
        rememberRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        rememberRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        chkRememberDevice = new JCheckBox("Remember this device");
        chkRememberDevice.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkRememberDevice.setForeground(dark ? DARK_MUTED : TEXT_MUTED);
        chkRememberDevice.setOpaque(false);
        chkRememberDevice.setFocusPainted(false);
        chkRememberDevice.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rememberRow.add(chkRememberDevice);

        String linkColor = dark ? "#93c5fd" : "#2563eb";
        JLabel lblTerms = new JLabel(
                "<html><div style='text-align:center; line-height:1.4;'>By signing in, you agree to PharmaGuard's <font color='" + linkColor + "'><u>Shift Policy</u></font> and <font color='" + linkColor + "'><u>Data Privacy Rules</u></font>.</div></html>",
                SwingConstants.CENTER
        );
        lblTerms.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTerms.setForeground(dark ? DARK_MUTED : TEXT_MUTED);
        lblTerms.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblTerms.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        formCol.add(brandRow);
        formCol.add(Box.createVerticalStrut(6));
        formCol.add(lblWelcome);
        formCol.add(Box.createVerticalStrut(2));
        formCol.add(lblSubtitle);
        formCol.add(Box.createVerticalStrut(12));
        formCol.add(roleRow);
        formCol.add(Box.createVerticalStrut(4));
        formCol.add(lblRoleAccessNote);
        formCol.add(Box.createVerticalStrut(14));
        formCol.add(userBox);
        formCol.add(Box.createVerticalStrut(12));
        formCol.add(passBox);
        formCol.add(Box.createVerticalStrut(8));
        formCol.add(optionsLine);
        formCol.add(Box.createVerticalStrut(16));
        formCol.add(actionButtonsRow);
        formCol.add(Box.createVerticalStrut(10));
        formCol.add(rememberRow);
        formCol.add(Box.createVerticalStrut(18));
        formCol.add(lblTerms);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        outerRight.add(formCol, gbc);

        return outerRight;
    }

    private void openSignUpDialog() {
        SignUpDialog dialog = new SignUpDialog(this);
        dialog.setVisible(true);
        String createdUser = dialog.getCreatedUsername();
        if (createdUser != null && !createdUser.isEmpty()) {
            txtUsername.setText(createdUser);
            txtPassword.setText("");
            txtPassword.requestFocusInWindow();
        }
    }

    private void updateRoleAccessNote(String roleKey) {
        lblRoleAccessNote.setText(getRoleDescription(roleKey));
    }

    private String getRoleDescription(String roleKey) {
        if ("SALESMAN".equals(roleKey)) {
            return "Salesman • FEFO stock queue, medicine selling & own daily sales";
        }
        return "Admin • Full shop, stock, supplier, disposal, sales & staff access";
    }

    private void attemptLogin() {
        String identifier = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (identifier.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter both username/email and password.",
                    "Missing Credentials",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            Set<String> userCols = DashboardFrame.getTableColumns(conn, "users");

            String idCol = userCols.contains("user_id") ? "user_id"
                    : userCols.contains("id") ? "id"
                    : "user_id";

            String userCol = userCols.contains("username") ? "username"
                    : userCols.contains("user_name") ? "user_name"
                    : "username";

            String emailCol = userCols.contains("email") ? "email" : null;

            String passCol = userCols.contains("password_hash") ? "password_hash"
                    : userCols.contains("password") ? "password"
                    : "password";

            String nameCol = userCols.contains("full_name") ? "full_name"
                    : userCols.contains("name") ? "name"
                    : userCol;

            String roleCol = userCols.contains("role") ? "role"
                    : userCols.contains("user_role") ? "user_role"
                    : null;

            String lookupCondition = (emailCol != null)
                    ? ("(LOWER(TRIM(" + userCol + ")) = LOWER(?) OR LOWER(TRIM(" + emailCol + ")) = LOWER(?))")
                    : ("LOWER(TRIM(" + userCol + ")) = LOWER(?)");

            String roleExpr = (roleCol != null) ? ("COALESCE(" + roleCol + ", 'Salesman')") : "'Salesman'";
            String sql = "SELECT " + idCol + " AS uid, " + userCol + " AS uname, " + nameCol + " AS fname, " + roleExpr + " AS urole, " + passCol + " AS pval " +
                    "FROM users WHERE " + lookupCondition + " LIMIT 1";

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, identifier);
                if (emailCol != null) {
                    pstmt.setString(2, identifier);
                }

                try (ResultSet rs = pstmt.executeQuery()) {
                    if (!rs.next()) {
                        JOptionPane.showMessageDialog(
                                this,
                                "Account not found. Please check your username or click 'Create New Account'.",
                                "Authentication Failed",
                                JOptionPane.ERROR_MESSAGE
                        );
                        return;
                    }

                    String storedPass = rs.getString("pval");
                    if (storedPass == null || !storedPass.equals(password)) {
                        JOptionPane.showMessageDialog(
                                this,
                                "Incorrect password. Please try again.",
                                "Authentication Failed",
                                JOptionPane.ERROR_MESSAGE
                        );
                        return;
                    }

                    int userId = rs.getInt("uid");
                    String dbUsername = rs.getString("uname");
                    String fullName = rs.getString("fname");
                    if (fullName == null || fullName.trim().isEmpty()) {
                        fullName = identifier;
                    }
                    String dbRole = rs.getString("urole");
                    if (dbRole == null || dbRole.trim().isEmpty()) {
                        dbRole = "Salesman";
                    }

                    String normalizedDbRole = dbRole.trim().toUpperCase(Locale.ROOT);
                    if (normalizedDbRole.contains("ADMIN") && !"imran_admin".equalsIgnoreCase(dbUsername)) {
                        JOptionPane.showMessageDialog(
                                this,
                                "Only the primary owner account ('imran_admin') is authorized for Admin access.",
                                "Admin Access Restricted",
                                JOptionPane.ERROR_MESSAGE
                        );
                        return;
                    }

                    boolean isDbAdmin = normalizedDbRole.contains("ADMIN");
                    if ("ADMIN".equals(selectedRoleFilter) && !isDbAdmin) {
                        JOptionPane.showMessageDialog(
                                this,
                                "This account is registered as '" + dbRole + "', not 'Admin'.",
                                "Role Mismatch",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }
                    if ("SALESMAN".equals(selectedRoleFilter) && isDbAdmin) {
                        JOptionPane.showMessageDialog(
                                this,
                                "This account is registered as 'Admin', not 'Salesman'.",
                                "Role Mismatch",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }

                    dispose();
                    new DashboardFrame(userId, fullName, dbRole).setVisible(true);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Database login error: " + ex.getMessage(),
                    "Connection Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // ==================== SALESMAN SIGN UP DIALOG ====================
    private static class SignUpDialog extends JDialog {
        private JTextField txtFullName;
        private JTextField txtNewUsername;
        private JTextField txtNewEmail;
        private JPasswordField txtNewPassword;
        private JPasswordField txtConfirmPassword;
        private String createdUsername;

        SignUpDialog(Frame owner) {
            super(owner, "PharmaGuard - Create Salesman Account", true);
            setSize(470, 520);
            setResizable(false);
            setLocationRelativeTo(owner);

            boolean dark = ThemeManager.isDarkMode();

            LiquidBgPanel bg = new LiquidBgPanel();
            bg.setLayout(new GridBagLayout());
            bg.setBorder(new EmptyBorder(18, 20, 18, 20));

            GlassPanel card = new GlassPanel(
                    22,
                    dark ? DARK_CARD_TOP : new Color(255, 255, 255, 252),
                    dark ? DARK_CARD_BOT : new Color(248, 250, 252, 245),
                    false
            );
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(new EmptyBorder(22, 26, 22, 26));

            JLabel lblTitle = new JLabel("Create New Account", SwingConstants.CENTER);
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
            lblTitle.setForeground(dark ? DARK_TEXT : TEXT_DARK);
            lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblTitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

            JLabel lblSub = new JLabel("Role: Salesman (FEFO Stock View, Medicine Sell & Own Daily Sales)", SwingConstants.CENTER);
            lblSub.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblSub.setForeground(dark ? new Color(147, 197, 253) : ROYAL_BLUE_BOT);
            lblSub.setAlignmentX(Component.CENTER_ALIGNMENT);
            lblSub.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

            txtFullName = new JTextField();
            StyledInputBox fullNameBox = new StyledInputBox(txtFullName, "Full Name (e.g. Rihan Al Zahin)", false);
            fullNameBox.setPreferredSize(new Dimension(360, 44));
            fullNameBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            fullNameBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            txtNewUsername = new JTextField();
            StyledInputBox userBox = new StyledInputBox(txtNewUsername, "Username (e.g. rihan_sales)", false);
            userBox.setPreferredSize(new Dimension(360, 44));
            userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            userBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            txtNewEmail = new JTextField();
            StyledInputBox emailBox = new StyledInputBox(txtNewEmail, "Email (optional)", false);
            emailBox.setPreferredSize(new Dimension(360, 44));
            emailBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            emailBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            txtNewPassword = new JPasswordField();
            StyledInputBox passBox = new StyledInputBox(txtNewPassword, "Create Password", true);
            passBox.setPreferredSize(new Dimension(360, 44));
            passBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            passBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            txtConfirmPassword = new JPasswordField();
            StyledInputBox confirmBox = new StyledInputBox(txtConfirmPassword, "Confirm Password", true);
            confirmBox.setPreferredSize(new Dimension(360, 44));
            confirmBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            confirmBox.setAlignmentX(Component.CENTER_ALIGNMENT);

            JPanel btnRow = new JPanel(new GridLayout(1, 2, 10, 0));
            btnRow.setOpaque(false);
            btnRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

            IosCornerButton btnCancel = new IosCornerButton(
                    "Cancel",
                    8f,
                    dark ? new Color(36, 36, 44) : new Color(241, 245, 249),
                    dark ? new Color(48, 48, 58) : new Color(226, 232, 240),
                    dark ? DARK_TEXT : TEXT_DARK
            );
            btnCancel.addActionListener(e -> dispose());

            IosCornerButton btnRegister = new IosCornerButton(
                    "Create Account",
                    8f,
                    ROYAL_BLUE_TOP,
                    ROYAL_BLUE_BOT,
                    Color.WHITE
            );
            btnRegister.addActionListener(e -> registerSalesman());

            btnRow.add(btnCancel);
            btnRow.add(btnRegister);

            card.add(lblTitle);
            card.add(Box.createVerticalStrut(4));
            card.add(lblSub);
            card.add(Box.createVerticalStrut(14));
            card.add(fullNameBox);
            card.add(Box.createVerticalStrut(10));
            card.add(userBox);
            card.add(Box.createVerticalStrut(10));
            card.add(emailBox);
            card.add(Box.createVerticalStrut(10));
            card.add(passBox);
            card.add(Box.createVerticalStrut(10));
            card.add(confirmBox);
            card.add(Box.createVerticalStrut(18));
            card.add(btnRow);

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.weighty = 1.0;
            gbc.fill = GridBagConstraints.BOTH;
            bg.add(card, gbc);

            setContentPane(bg);
        }

        private String resolveCompatibleRole(Connection conn, String roleCol, String desiredRole) throws SQLException {
            if (roleCol == null) return desiredRole;
            try (Statement st = conn.createStatement();
                 ResultSet showRs = st.executeQuery("SHOW COLUMNS FROM users LIKE '" + roleCol + "'")) {
                if (showRs.next()) {
                    String fullType = showRs.getString("Type");
                    if (fullType != null) {
                        String lower = fullType.toLowerCase(Locale.ROOT);
                        if (lower.startsWith("enum(") && !lower.contains("'salesman'")) {
                            try (Statement alterSt = conn.createStatement()) {
                                alterSt.executeUpdate("ALTER TABLE users MODIFY COLUMN " + roleCol + " VARCHAR(30) NOT NULL DEFAULT 'Salesman'");
                                return "Salesman";
                            } catch (SQLException ignore) {
                                if (lower.contains("'pharmacist'")) return "Pharmacist";
                                if (lower.contains("'staff'")) return "Staff";
                                if (lower.contains("'user'")) return "User";
                            }
                        }
                    }
                }
            }
            return desiredRole;
        }

        private void registerSalesman() {
            String fullName = txtFullName.getText().trim();
            String username = txtNewUsername.getText().trim();
            String email = txtNewEmail.getText().trim();
            String password = new String(txtNewPassword.getPassword());
            String confirm = new String(txtConfirmPassword.getPassword());

            if (fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Full Name, Username, and Password are required.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            if (!password.equals(confirm)) {
                JOptionPane.showMessageDialog(
                        this,
                        "Password and Confirm Password do not match.",
                        "Password Mismatch",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                Set<String> userCols = DashboardFrame.getTableColumns(conn, "users");

                String userCol = userCols.contains("username") ? "username"
                        : userCols.contains("user_name") ? "user_name"
                        : "username";

                String emailCol = userCols.contains("email") ? "email" : null;

                String passCol = userCols.contains("password_hash") ? "password_hash"
                        : userCols.contains("password") ? "password"
                        : "password";

                String nameCol = userCols.contains("full_name") ? "full_name"
                        : userCols.contains("name") ? "name"
                        : null;

                String roleCol = userCols.contains("role") ? "role"
                        : userCols.contains("user_role") ? "user_role"
                        : null;

                String checkSql = (emailCol != null && !email.isEmpty())
                        ? ("SELECT 1 FROM users WHERE LOWER(" + userCol + ") = LOWER(?) OR LOWER(" + emailCol + ") = LOWER(?) LIMIT 1")
                        : ("SELECT 1 FROM users WHERE LOWER(" + userCol + ") = LOWER(?) LIMIT 1");

                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, username);
                    if (emailCol != null && !email.isEmpty()) {
                        checkStmt.setString(2, email);
                    }
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            JOptionPane.showMessageDialog(
                                    this,
                                    "An account with this username or email already exists.",
                                    "Duplicate Account",
                                    JOptionPane.WARNING_MESSAGE
                            );
                            return;
                        }
                    }
                }

                String finalRole = resolveCompatibleRole(conn, roleCol, "Salesman");

                List<String> cols = new ArrayList<>();
                List<String> params = new ArrayList<>();

                if (nameCol != null) {
                    cols.add(nameCol);
                    params.add(fullName);
                }
                cols.add(userCol);
                params.add(username);

                if (emailCol != null && !email.isEmpty()) {
                    cols.add(emailCol);
                    params.add(email);
                }
                if (roleCol != null) {
                    cols.add(roleCol);
                    params.add(finalRole);
                }
                cols.add(passCol);
                params.add(password);

                StringBuilder placeholders = new StringBuilder();
                for (int i = 0; i < cols.size(); i++) {
                    if (i > 0) placeholders.append(", ");
                    placeholders.append("?");
                }

                String insertSql = "INSERT INTO users (" + String.join(", ", cols) + ") VALUES (" + placeholders + ")";
                try (PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
                    for (int i = 0; i < params.size(); i++) {
                        insStmt.setString(i + 1, params.get(i));
                    }
                    insStmt.executeUpdate();
                }

                createdUsername = username;
                JOptionPane.showMessageDialog(
                        this,
                        "Salesman account '" + username + "' created successfully! You can now sign in.",
                        "Account Created",
                        JOptionPane.INFORMATION_MESSAGE
                );
                dispose();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not create account: " + ex.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }

        String getCreatedUsername() {
            return createdUsername;
        }
    }

    // ==================== ROLE SELECTOR CHIP ====================
    private static class RoleChipButton extends JButton {
        private boolean selectedChip;

        RoleChipButton(String text, boolean selectedChip) {
            super(text);
            this.selectedChip = selectedChip;
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(7, 16, 7, 16));
            updateFg();
        }

        void setSelectedChip(boolean selectedChip) {
            this.selectedChip = selectedChip;
            updateFg();
            repaint();
        }

        private void updateFg() {
            boolean dark = ThemeManager.isDarkMode();
            setForeground(selectedChip ? Color.WHITE : (dark ? DARK_TEXT : new Color(51, 65, 85)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Shape pill = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h - 2, h - 2);
            boolean dark = ThemeManager.isDarkMode();

            if (selectedChip) {
                g2.setPaint(new GradientPaint(0, 0, ROYAL_BLUE_TOP, 0, h, ROYAL_BLUE_BOT));
                g2.fill(pill);
            } else {
                g2.setColor(dark ? DARK_INPUT_BG : new Color(241, 245, 249));
                g2.fill(pill);
                g2.setColor(dark ? DARK_BORDER : BORDER_SOFT);
                g2.setStroke(new BasicStroke(1.1f));
                g2.draw(pill);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ==================== ROUNDED INPUT FIELD ====================
    private static class StyledInputBox extends JPanel {
        StyledInputBox(JTextField field, String placeholder, boolean isPassword) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(8, 16, 8, 16));

            boolean dark = ThemeManager.isDarkMode();
            field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            field.setForeground(dark ? DARK_TEXT : TEXT_DARK);
            field.setCaretColor(dark ? DARK_TEXT : TEXT_DARK);
            field.setOpaque(false);
            field.setBorder(null);
            if (isPassword && field instanceof JPasswordField) {
                ((JPasswordField) field).setEchoChar('•');
            }

            JLabel lblPlaceholder = new JLabel(placeholder);
            lblPlaceholder.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lblPlaceholder.setForeground(dark ? DARK_MUTED : new Color(148, 163, 184));

            Runnable refreshPlaceholder = () -> lblPlaceholder.setVisible(field.getText().isEmpty());
            refreshPlaceholder.run();

            field.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    refreshPlaceholder.run();
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    refreshPlaceholder.run();
                    repaint();
                }
            });

            field.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    refreshPlaceholder.run();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    refreshPlaceholder.run();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    refreshPlaceholder.run();
                }
            });

            JPanel layered = new JPanel(new BorderLayout());
            layered.setOpaque(false);
            layered.add(field, BorderLayout.CENTER);
            layered.add(lblPlaceholder, BorderLayout.WEST);

            lblPlaceholder.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    field.requestFocusInWindow();
                }
            });

            add(layered, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Shape box = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 11, 11);
            boolean dark = ThemeManager.isDarkMode();

            g2.setColor(dark ? DARK_INPUT_BG : Color.WHITE);
            g2.fill(box);

            g2.setColor(dark ? DARK_BORDER : BORDER_SOFT);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(box);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ==================== RESPONSIVE PROFESSIONAL PHARMACY VECTOR SCENE ====================
    private static class PharmacyVectorIllustration extends JComponent {
        private static final Color HAIR_COLOR = new Color(68, 45, 32);
        private static final Color SKIN_COLOR = new Color(254, 215, 170);
        private static final Color SHOE_UPPER = new Color(51, 65, 85);
        private static final Color SHOE_SOLE = new Color(226, 232, 240);

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                g2.dispose();
                return;
            }

            double logicalW = 420.0;
            double logicalH = 320.0;
            double scale = Math.min(w / logicalW, h / logicalH) * 0.96;
            double offsetX = (w - logicalW * scale) / 2.0;
            double offsetY = (h - logicalH * scale) / 2.0;

            g2.translate(offsetX, offsetY);
            g2.scale(scale, scale);

            g2.setColor(new Color(148, 163, 184, 65));
            g2.fillOval(55, 272, 310, 26);

            g2.setColor(new Color(255, 255, 255, 195));
            g2.fill(new RoundRectangle2D.Float(275, 48, 118, 175, 16, 16));
            g2.setColor(new Color(191, 219, 254));
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Float(275, 48, 118, 175, 16, 16));

            g2.drawLine(288, 108, 380, 108);
            g2.drawLine(288, 166, 380, 166);

            g2.setColor(new Color(59, 130, 246));
            g2.fill(new RoundRectangle2D.Float(294, 72, 24, 30, 5, 5));
            g2.setColor(new Color(16, 185, 129));
            g2.fill(new RoundRectangle2D.Float(324, 76, 22, 26, 5, 5));
            g2.setColor(new Color(245, 158, 11));
            g2.fill(new RoundRectangle2D.Float(352, 74, 20, 28, 5, 5));

            g2.setColor(new Color(219, 234, 254));
            g2.fill(new RoundRectangle2D.Float(296, 130, 22, 30, 6, 6));
            g2.setColor(ROYAL_BLUE_BOT);
            g2.fillRect(299, 125, 16, 6);

            g2.setColor(new Color(209, 250, 229));
            g2.fill(new RoundRectangle2D.Float(326, 132, 22, 28, 6, 6));
            g2.setColor(new Color(5, 150, 105));
            g2.fillRect(329, 127, 16, 6);

            int cardX = 126;
            int cardY = 34;
            int cardW = 166;
            int cardH = 224;

            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(cardX, cardY, cardW, cardH, 22, 22));
            g2.setColor(new Color(147, 197, 253));
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(new RoundRectangle2D.Float(cardX, cardY, cardW, cardH, 22, 22));

            g2.setPaint(new GradientPaint(cardX, cardY, ROYAL_BLUE_TOP, cardX + cardW, cardY, ROYAL_BLUE_BOT));
            g2.fill(new RoundRectangle2D.Float(cardX + 10, cardY + 12, cardW - 20, 68, 14, 14));

            int cx = cardX + cardW / 2;
            int cy = cardY + 46;
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(cx - 5, cy - 17, 10, 34, 4, 4));
            g2.fill(new RoundRectangle2D.Float(cx - 17, cy - 5, 34, 10, 4, 4));

            g2.setColor(new Color(241, 245, 249));
            g2.fill(new RoundRectangle2D.Float(cardX + 14, cardY + 94, cardW - 28, 28, 8, 8));
            g2.fill(new RoundRectangle2D.Float(cardX + 14, cardY + 130, cardW - 28, 28, 8, 8));

            g2.setColor(new Color(16, 185, 129));
            g2.fillOval(cardX + 22, cardY + 104, 8, 8);
            g2.setColor(new Color(245, 158, 11));
            g2.fillOval(cardX + 22, cardY + 140, 8, 8);

            g2.setColor(new Color(148, 163, 184));
            g2.fill(new RoundRectangle2D.Float(cardX + 38, cardY + 105, 76, 6, 3, 3));
            g2.fill(new RoundRectangle2D.Float(cardX + 38, cardY + 141, 62, 6, 3, 3));

            g2.setColor(new Color(209, 250, 229));
            g2.fill(new RoundRectangle2D.Float(cardX + 22, cardY + 174, cardW - 44, 30, 15, 15));
            g2.setColor(new Color(6, 95, 70));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            String statusTxt = "FEFO QUEUE ACTIVE";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(statusTxt, cardX + (cardW - fm.stringWidth(statusTxt)) / 2, cardY + 193);

            int px = 76;
            int py = 112;

            // Head
            g2.setColor(SKIN_COLOR);
            g2.fillOval(px - 18, py, 36, 36);

            // Smooth natural short hair (no harsh cut-out border)
            GeneralPath hair = new GeneralPath();
            hair.moveTo(px - 18, py + 13);
            hair.curveTo(px - 19, py - 5, px + 19, py - 5, px + 18, py + 13);
            hair.curveTo(px + 10, py + 8, px - 10, py + 8, px - 18, py + 13);
            hair.closePath();
            g2.setColor(HAIR_COLOR);
            g2.fill(hair);

            // Torso / Jacket
            g2.setPaint(new GradientPaint(px - 24, py + 38, ROYAL_BLUE_TOP, px + 24, py + 104, ROYAL_BLUE_BOT));
            g2.fill(new RoundRectangle2D.Float(px - 24, py + 38, 48, 66, 16, 16));

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawArc(px - 10, py + 38, 20, 18, 180, 180);

            // Legs
            g2.setColor(new Color(30, 58, 138));
            g2.fill(new RoundRectangle2D.Float(px - 18, py + 100, 15, 51, 6, 6));
            g2.fill(new RoundRectangle2D.Float(px + 3, py + 100, 15, 51, 6, 6));

            // Clean low-profile shoes with soft sole
            g2.setColor(SHOE_UPPER);
            g2.fill(new RoundRectangle2D.Float(px - 20, py + 147, 19, 8, 4, 4));
            g2.fill(new RoundRectangle2D.Float(px + 3, py + 147, 19, 8, 4, 4));

            g2.setColor(SHOE_SOLE);
            g2.fill(new RoundRectangle2D.Float(px - 20, py + 153, 19, 3, 1.5f, 1.5f));
            g2.fill(new RoundRectangle2D.Float(px + 3, py + 153, 19, 3, 1.5f, 1.5f));

            int bx = 312;
            int by = 192;
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(bx, by + 16, 46, 74, 12, 12));
            g2.setColor(ROYAL_BLUE_TOP);
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Float(bx, by + 16, 46, 74, 12, 12));

            g2.setColor(ROYAL_BLUE_BOT);
            g2.fill(new RoundRectangle2D.Float(bx + 6, by + 4, 34, 14, 6, 6));

            g2.setColor(new Color(219, 234, 254));
            g2.fillRect(bx + 4, by + 40, 38, 22);
            g2.setColor(ROYAL_BLUE_BOT);
            g2.fillRect(bx + 12, by + 49, 22, 4);

            g2.translate(284, 256);
            g2.rotate(Math.toRadians(-28));
            g2.setColor(ROYAL_BLUE_TOP);
            g2.fill(new RoundRectangle2D.Float(-16, -6, 16, 12, 6, 6));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(0, -6, 16, 12, 6, 6));
            g2.setColor(new Color(147, 197, 253));
            g2.draw(new RoundRectangle2D.Float(-16, -6, 32, 12, 6, 6));

            g2.dispose();
        }
    }
}