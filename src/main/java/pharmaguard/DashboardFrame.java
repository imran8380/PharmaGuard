package pharmaguard;

import pharmaguard.GlassUiComponents.*;
import pharmaguard.InvoicePdfDialog.InvoiceRecord;
import pharmaguard.InvoicePdfDialog.SaleLine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

public class DashboardFrame extends JFrame {
    private static final Color ASH_BG_TOP = new Color(224, 230, 238);
    private static final Color ASH_BG_BOTTOM = new Color(206, 214, 226);
    private static final Color ASH_TABLE_EVEN = new Color(233, 238, 245);
    private static final Color ASH_TABLE_ODD = new Color(222, 229, 239);
    private static final Color ASH_TABLE_HEADER = new Color(211, 219, 231);
    private static final Color ASH_BORDER = new Color(130, 145, 166, 145);

    private static final List<String> CANDIDATE_DATE_COLS = Arrays.asList(
            "sale_timestamp", "sale_date", "created_at", "order_date", "created_date",
            "sold_at", "date", "sale_datetime", "timestamp", "txn_date", "entry_date"
    );

    private final int currentUserId;
    private final String currentUserName;
    private final String currentUserRole;

    private JTable fefoTable;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> rowSorter;

    private JTextField txtSearch;
    private JComboBox<MedicineItem> cmbMedicine;
    private JTextField txtDispenseQty;

    private JLabel lblCatValid;
    private JLabel lblCatSoon;
    private JLabel lblCatExpired;
    private JLabel lblCatLow;
    private JLabel lblCatTotal;

    private JPanel alertsListPanel;

    private String activeStatusFilter = "ALL";
    private LocalDate selectedCalendarDate = LocalDate.now();
    private YearMonth selectedMonth = YearMonth.now();

    public DashboardFrame(int userId, String fullName, String role) {
        this.currentUserId = userId;
        this.currentUserName = fullName;
        this.currentUserRole = role;

        setTitle("PharmaGuard - " + (isAdmin() ? "Owner / Admin Dashboard" : "Salesman FEFO POS"));
        setSize(1340, 790);
        setMinimumSize(new Dimension(1180, 710));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        rebuildEntireDashboard();
    }

    private void rebuildEntireDashboard() {
        JPanel root = new JPanel(new BorderLayout(14, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), w, h, new Color(8, 13, 24)));
                    g2.fillRect(0, 0, w, h);

                    g2.setPaint(new RadialGradientPaint(
                            new Point((int) (w * 0.2), (int) (h * 0.2)),
                            Math.max(w, h) * 0.55f,
                            new float[]{0f, 1f},
                            new Color[]{new Color(37, 99, 235, 55), new Color(37, 99, 235, 0)}
                    ));
                    g2.fillRect(0, 0, w, h);
                } else {
                    g2.setPaint(new GradientPaint(0, 0, ASH_BG_TOP, w, h, ASH_BG_BOTTOM));
                    g2.fillRect(0, 0, w, h);

                    g2.setPaint(new RadialGradientPaint(
                            new Point((int) (w * 0.2), (int) (h * 0.2)),
                            Math.max(w, h) * 0.52f,
                            new float[]{0f, 1f},
                            new Color[]{new Color(148, 163, 184, 52), new Color(148, 163, 184, 0)}
                    ));
                    g2.fillRect(0, 0, w, h);
                }

                g2.dispose();
            }
        };
        root.setBorder(new EmptyBorder(14, 14, 14, 14));
        setContentPane(root);

        root.add(createLeftSidebar(), BorderLayout.WEST);
        root.add(createCenterMainArea(), BorderLayout.CENTER);
        root.add(createRightSidebar(), BorderLayout.EAST);

        ThemeManager.applyTheme(root);
        applyAshBodyOverrides(root);
        loadMedicinesCombo();
        refreshAllData();
        revalidate();
        repaint();
    }

    private void applyAshBodyOverrides(Container container) {
        boolean dark = ThemeManager.isDarkMode();
        if (!dark) {
            if (fefoTable != null) {
                fefoTable.setOpaque(true);
                fefoTable.setFillsViewportHeight(true);
                fefoTable.setBackground(ASH_TABLE_EVEN);
                fefoTable.setForeground(new Color(15, 23, 42));
            }
        } else if (fefoTable != null) {
            fefoTable.setOpaque(false);
            fefoTable.setFillsViewportHeight(true);
            fefoTable.setBackground(ThemeManager.tableBg());
        }

        for (Component c : container.getComponents()) {
            if (!dark && c instanceof JScrollPane sp) {
                if (sp.getViewport().getView() == fefoTable) {
                    sp.setBorder(new LineBorder(ASH_BORDER, 1, true));
                    sp.getViewport().setOpaque(true);
                    sp.getViewport().setBackground(ASH_TABLE_EVEN);
                } else {
                    sp.setBorder(null);
                    sp.setOpaque(false);
                    sp.getViewport().setOpaque(false);
                }
            }
            if (c instanceof Container sub) {
                applyAshBodyOverrides(sub);
            }
        }
    }

    private GlassPanel createThemedGlassPanel(int arc, boolean hoverable, LayoutManager layout, Insets padding) {
        GlassPanel panel = new GlassPanel(arc, ThemeManager.cardTop(), ThemeManager.cardBottom(), hoverable);
        panel.setLayout(layout);
        panel.setBorder(new EmptyBorder(padding));
        return panel;
    }

    private IosCircleSearchBar createThemedSearchBar() {
        IosCircleSearchBar bar = new IosCircleSearchBar();
        if (ThemeManager.isDarkMode()) {
            bar.setBackground(ThemeManager.searchDarkBg());
            bar.setForeground(ThemeManager.textPrimary());
            JTextField tf = bar.getTextField();
            tf.setOpaque(false);
            tf.setBackground(new Color(0, 0, 0, 0));
            tf.setForeground(ThemeManager.textPrimary());
            tf.setCaretColor(ThemeManager.textPrimary());
            styleChildrenForDarkSearch(bar);
        }
        return bar;
    }

    private void styleChildrenForDarkSearch(Container container) {
        for (Component c : container.getComponents()) {
            if (c instanceof JTextField tf) {
                tf.setOpaque(false);
                tf.setForeground(ThemeManager.textPrimary());
                tf.setCaretColor(ThemeManager.textPrimary());
            } else if (c instanceof JLabel lbl) {
                lbl.setForeground(ThemeManager.textSecondary());
            } else if (c instanceof Container sub) {
                styleChildrenForDarkSearch(sub);
            }
        }
    }

    private <T> void stylePillComboBox(JComboBox<T> combo, JComponent wrapper, boolean dark) {
        Color pillBg = dark ? ThemeManager.searchDarkBg() : new Color(241, 245, 250);
        Color textFg = dark ? ThemeManager.textPrimary() : new Color(15, 23, 42);
        Color arrowFg = dark ? new Color(203, 213, 225) : new Color(71, 85, 105);

        wrapper.setBackground(pillBg);
        combo.setOpaque(false);
        combo.setBackground(new Color(0, 0, 0, 0));
        combo.setForeground(textFg);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 4));
        combo.setFocusable(false);

        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int w = getWidth();
                        int h = getHeight();
                        int cx = w / 2;
                        int cy = h / 2;

                        g2.setColor(arrowFg);
                        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 4, cy - 2, cx, cy + 3);
                        g2.drawLine(cx, cy + 3, cx + 4, cy - 2);
                        g2.dispose();
                    }
                };
                btn.setOpaque(false);
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                btn.setPreferredSize(new Dimension(26, 28));
                return btn;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // Prevent rectangular white/grey background fill inside the pill
            }
        });

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                if (index == -1) {
                    lbl.setOpaque(false);
                    lbl.setForeground(textFg);
                    lbl.setBorder(new EmptyBorder(0, 4, 0, 4));
                } else {
                    lbl.setOpaque(true);
                    lbl.setBorder(new EmptyBorder(6, 10, 6, 10));
                    if (isSelected) {
                        lbl.setBackground(ThemeManager.accentPrimary());
                        lbl.setForeground(Color.WHITE);
                    } else {
                        lbl.setBackground(dark ? new Color(24, 32, 48) : Color.WHITE);
                        lbl.setForeground(textFg);
                    }
                }
                return lbl;
            }
        });
    }

    private boolean isAdmin() {
        return currentUserRole != null && currentUserRole.trim().toUpperCase(Locale.ROOT).contains("ADMIN");
    }

    private void showAdminOnlyWarning(String feature) {
        JOptionPane.showMessageDialog(
                this,
                "Only the Pharmacy Owner (Admin) can access '" + feature + "'.",
                "Owner Access Only",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private JPanel createLeftSidebar() {
        boolean dark = ThemeManager.isDarkMode();

        GlassPanel sidebar = createThemedGlassPanel(24, false, new BorderLayout(), new Insets(18, 14, 16, 14));
        sidebar.setPreferredSize(new Dimension(215, 0));

        JPanel topMenu = new JPanel();
        topMenu.setOpaque(false);
        topMenu.setLayout(new BoxLayout(topMenu, BoxLayout.Y_AXIS));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        JLabel badge = new JLabel("P", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(59, 130, 246), getWidth(), getHeight(), new Color(37, 99, 235)));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setPreferredSize(new Dimension(28, 28));
        badge.setFont(new Font("Segoe UI", Font.BOLD, 14));
        badge.setForeground(Color.WHITE);

        JLabel lblBrand = new JLabel("PharmaGuard");
        lblBrand.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblBrand.setForeground(ThemeManager.textPrimary());

        brandRow.add(badge);
        brandRow.add(lblBrand);

        topMenu.add(brandRow);
        topMenu.add(Box.createVerticalStrut(18));

        GlassPanel navContainer = createThemedGlassPanel(22, false, null, new Insets(6, 6, 6, 6));
        navContainer.setLayout(new BoxLayout(navContainer, BoxLayout.Y_AXIS));
        navContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        List<String> itemList = isAdmin()
                ? Arrays.asList("Dashboard", "FEFO Batches", "Medicines", "Add Batch", "All Sales Today", "Monthly Sales", "Suppliers", "Disposal Logs", "Users")
                : Arrays.asList("FEFO Stock", "Stock Status", "My Sales Today", "Monthly Sales");

        List<LiquidGlassNavButton> buttons = new ArrayList<>();
        for (int i = 0; i < itemList.size(); i++) {
            String name = itemList.get(i);
            LiquidGlassNavButton btn = new LiquidGlassNavButton("   " + name, i == 0);
            btn.setForeground(dark ? ThemeManager.textPrimary() : new Color(15, 23, 42));
            buttons.add(btn);

            btn.addActionListener(e -> {
                for (LiquidGlassNavButton b : buttons) {
                    b.setActiveState(false);
                    b.setForeground(ThemeManager.textPrimary());
                }
                btn.setActiveState(true);
                btn.setForeground(ThemeManager.textPrimary());
                handleMenuClick(name);
            });

            navContainer.add(btn);
            if (i < itemList.size() - 1) {
                navContainer.add(Box.createVerticalStrut(4));
            }
        }

        topMenu.add(navContainer);
        sidebar.add(topMenu, BorderLayout.NORTH);

        JPanel bottomActions = new JPanel();
        bottomActions.setOpaque(false);
        bottomActions.setLayout(new BoxLayout(bottomActions, BoxLayout.Y_AXIS));

        LiquidGlassPillButton btnLogout = new LiquidGlassPillButton(
                "Logout",
                dark ? new Color(153, 27, 27, 210) : new Color(245, 198, 203, 225),
                dark ? new Color(185, 28, 28, 235) : new Color(235, 175, 182, 240),
                dark ? new Color(254, 202, 202) : new Color(159, 18, 57)
        );
        btnLogout.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnLogout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        bottomActions.add(btnLogout);

        sidebar.add(bottomActions, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(sidebar, BorderLayout.CENTER);
        return wrapper;
    }

    private void handleMenuClick(String item) {
        switch (item) {
            case "Dashboard":
            case "FEFO Batches":
            case "FEFO Stock":
                activeStatusFilter = "ALL";
                refreshAllData();
                break;
            case "Stock Status":
                showTableModal("Stock Status");
                break;
            case "My Sales Today":
            case "All Sales Today":
                selectedCalendarDate = LocalDate.now();
                showSalesForDate(LocalDate.now());
                break;
            case "Monthly Sales":
                showMonthlySalesDialog();
                break;
            case "Add Batch":
                if (!isAdmin()) {
                    showAdminOnlyWarning("Add Batch");
                    return;
                }
                openAddBatchDialog();
                break;
            case "Medicines":
            case "Suppliers":
            case "Disposal Logs":
            case "Users":
                if (!isAdmin()) {
                    showAdminOnlyWarning(item);
                    return;
                }
                showTableModal(item);
                break;
        }
    }

    private JPanel createCenterMainArea() {
        boolean dark = ThemeManager.isDarkMode();

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);

        JPanel upperSection = new JPanel();
        upperSection.setOpaque(false);
        upperSection.setLayout(new BoxLayout(upperSection, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new BorderLayout(10, 0));
        topRow.setOpaque(false);
        topRow.setPreferredSize(new Dimension(0, 46));
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        IosCircleSearchBar searchBar = createThemedSearchBar();
        txtSearch = searchBar.getTextField();
        txtSearch.addActionListener(e -> applyFilters());

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTop.setOpaque(false);

        LiquidGlassPillButton btnFind = new LiquidGlassPillButton(
                "Search",
                dark ? ThemeManager.surfaceSubtle() : new Color(232, 237, 244, 235),
                dark ? new Color(37, 99, 235, 165) : new Color(214, 222, 234, 245),
                ThemeManager.textPrimary()
        );
        btnFind.addActionListener(e -> applyFilters());
        rightTop.add(btnFind);

        LiquidGlassPillButton btnDarkMode = new LiquidGlassPillButton(
                dark ? "Light Mode" : "Dark Mode",
                dark ? ThemeManager.surfaceSubtle() : new Color(232, 237, 244, 235),
                dark ? new Color(37, 99, 235, 165) : new Color(214, 222, 234, 245),
                ThemeManager.textPrimary()
        );
        btnDarkMode.addActionListener(e -> {
            ThemeManager.setDarkMode(!ThemeManager.isDarkMode());
            rebuildEntireDashboard();
        });
        rightTop.add(btnDarkMode);

        if (isAdmin()) {
            LiquidGlassPillButton btnAddNew = new LiquidGlassPillButton(
                    "+ Add Batch",
                    ThemeManager.accentPrimary(),
                    ThemeManager.accentHover(),
                    Color.WHITE
            );
            btnAddNew.addActionListener(e -> openAddBatchDialog());
            rightTop.add(btnAddNew);
        } else {
            LiquidGlassPillButton btnMySales = new LiquidGlassPillButton(
                    "My Sales Today",
                    ThemeManager.accentPrimary(),
                    ThemeManager.accentHover(),
                    Color.WHITE
            );
            btnMySales.addActionListener(e -> showSalesForDate(LocalDate.now()));
            rightTop.add(btnMySales);
        }

        topRow.add(searchBar, BorderLayout.CENTER);
        topRow.add(rightTop, BorderLayout.EAST);

        ZoomBannerPanel banner = new ZoomBannerPanel();
        banner.setLayout(new BorderLayout(12, 0));
        banner.setBorder(new EmptyBorder(20, 26, 20, 26));
        banner.setPreferredSize(new Dimension(0, 148));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 148));

        JPanel bannerLeft = new JPanel();
        bannerLeft.setOpaque(false);
        bannerLeft.setLayout(new BoxLayout(bannerLeft, BoxLayout.Y_AXIS));

        JLabel lblWelcome = new JLabel("Welcome, " + currentUserName);
        lblWelcome.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblWelcome.setForeground(Color.WHITE);
        lblWelcome.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblBannerDesc = new JLabel(isAdmin()
                ? "Owner Mode: Full control over batches, suppliers, disposals, staff accounts, and total shop sales."
                : "Salesman Mode: Sell top FEFO batches first, check stock availability, and track your own sales today.");
        lblBannerDesc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblBannerDesc.setForeground(new Color(224, 242, 254));
        lblBannerDesc.setBorder(new EmptyBorder(4, 0, 10, 0));
        lblBannerDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        LiquidGlassPillButton btnBannerAction = new LiquidGlassPillButton(
                isAdmin() ? "Review Expired" : "Check Stock Availability",
                dark ? new Color(30, 58, 138, 220) : new Color(238, 243, 250, 238),
                dark ? new Color(37, 99, 235, 245) : new Color(221, 230, 242, 248),
                dark ? Color.WHITE : new Color(30, 58, 138)
        );
        btnBannerAction.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnBannerAction.addActionListener(e -> {
            if (isAdmin()) {
                activeStatusFilter = "EXPIRED".equals(activeStatusFilter) ? "ALL" : "EXPIRED";
                applyFilters();
            } else {
                showTableModal("Stock Status");
            }
        });

        bannerLeft.add(lblWelcome);
        bannerLeft.add(lblBannerDesc);
        bannerLeft.add(btnBannerAction);

        JLabel lblBadgeRight = new JLabel(isAdmin() ? "ADMIN • OWNER" : "SALESMAN • POS");
        lblBadgeRight.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblBadgeRight.setForeground(new Color(224, 242, 254));

        banner.add(bannerLeft, BorderLayout.CENTER);
        banner.add(lblBadgeRight, BorderLayout.EAST);

        JPanel secHeader = new JPanel(new BorderLayout());
        secHeader.setOpaque(false);
        secHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel lblSecTitle = new JLabel("FEFO Stock Overview");
        lblSecTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblSecTitle.setForeground(ThemeManager.textPrimary());

        LiquidGlassPillButton btnViewAll = new LiquidGlassPillButton(
                "View All",
                dark ? ThemeManager.surfaceSubtle() : new Color(232, 237, 244, 230),
                dark ? new Color(37, 99, 235, 165) : new Color(214, 222, 234, 245),
                dark ? ThemeManager.textPrimary() : new Color(30, 58, 138)
        );
        btnViewAll.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnViewAll.setMargin(new Insets(3, 12, 3, 12));
        btnViewAll.addActionListener(e -> {
            activeStatusFilter = "ALL";
            txtSearch.setText("");
            applyFilters();
        });

        secHeader.add(lblSecTitle, BorderLayout.WEST);
        secHeader.add(btnViewAll, BorderLayout.EAST);

        JPanel fiveCardsRow = new JPanel(new GridLayout(1, 5, 10, 0));
        fiveCardsRow.setOpaque(false);
        fiveCardsRow.setPreferredSize(new Dimension(0, 114));
        fiveCardsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 114));

        lblCatValid = new JLabel("0", SwingConstants.CENTER);
        lblCatSoon = new JLabel("0", SwingConstants.CENTER);
        lblCatExpired = new JLabel("0", SwingConstants.CENTER);
        lblCatLow = new JLabel("0", SwingConstants.CENTER);
        lblCatTotal = new JLabel("0", SwingConstants.CENTER);

        fiveCardsRow.add(createFiveCardItem("Valid Stock", lblCatValid, new Color(5, 150, 105), "VALID", "SHIELD"));
        fiveCardsRow.add(createFiveCardItem("Expiring Soon", lblCatSoon, new Color(217, 119, 6), "EXPIRING SOON", "CLOCK"));
        fiveCardsRow.add(createFiveCardItem("Expired", lblCatExpired, new Color(220, 38, 38), "EXPIRED", "ALERT"));
        fiveCardsRow.add(createFiveCardItem("Low / Out Stock", lblCatLow, new Color(37, 99, 235), "ALL", "LOW"));
        fiveCardsRow.add(createFiveCardItem("Active Batches", lblCatTotal, new Color(37, 99, 235), "ALL", "BOX"));

        upperSection.add(topRow);
        upperSection.add(Box.createVerticalStrut(10));
        upperSection.add(banner);
        upperSection.add(Box.createVerticalStrut(10));
        upperSection.add(secHeader);
        upperSection.add(Box.createVerticalStrut(6));
        upperSection.add(fiveCardsRow);

        GlassPanel tableCard = createThemedGlassPanel(22, false, new BorderLayout(8, 10), new Insets(14, 16, 14, 16));

        JPanel tableTop = new JPanel(new BorderLayout());
        tableTop.setOpaque(false);

        JLabel lblTableHeading = new JLabel("FEFO Dispense Queue (Sell Earliest Expiry First)");
        lblTableHeading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTableHeading.setForeground(ThemeManager.textPrimary());

        JLabel lblHint = new JLabel("Top rows expire soonest");
        lblHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblHint.setForeground(ThemeManager.textSecondary());

        tableTop.add(lblTableHeading, BorderLayout.WEST);
        tableTop.add(lblHint, BorderLayout.EAST);

        String[] cols = {"Batch ID", "Medicine", "Generic", "Batch No", "Expiry Date", "Stock", "Price", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        fefoTable = new JTable(tableModel);
        fefoTable.setRowHeight(36);
        fefoTable.setShowGrid(false);
        fefoTable.setIntercellSpacing(new Dimension(0, 0));
        fefoTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fefoTable.setOpaque(!dark);
        fefoTable.setFillsViewportHeight(true);
        fefoTable.setBackground(dark ? ThemeManager.tableBg() : ASH_TABLE_EVEN);
        fefoTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = fefoTable.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                boolean isDark = ThemeManager.isDarkMode();
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setForeground(isDark ? ThemeManager.textPrimary() : new Color(30, 41, 59));
                lbl.setBackground(isDark ? ThemeManager.tableHeaderBg() : ASH_TABLE_HEADER);
                lbl.setHorizontalAlignment(column == 0 || column == 5 || column == 6 ? SwingConstants.CENTER : SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, isDark ? ThemeManager.borderCrisp() : ASH_BORDER),
                        new EmptyBorder(0, 10, 0, 10)
                ));
                return lbl;
            }
        });

        rowSorter = new TableRowSorter<>(tableModel);
        fefoTable.setRowSorter(rowSorter);

        fefoTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private String currentStatus = "VALID";
            private boolean rowSelected = false;
            private int currentCol = 0;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modelRow = table.convertRowIndexToModel(row);
                currentStatus = tableModel.getValueAt(modelRow, 7).toString();
                rowSelected = isSelected;
                currentCol = column;

                boolean isDark = ThemeManager.isDarkMode();
                c.setOpaque(true);
                c.setHorizontalAlignment(column == 0 || column == 5 || column == 6 ? SwingConstants.CENTER : SwingConstants.LEFT);
                c.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, isDark ? ThemeManager.borderCrisp() : ASH_BORDER),
                        new EmptyBorder(0, 10, 0, 10)
                ));

                if (column == 1) {
                    c.setFont(new Font("Segoe UI", Font.BOLD, 13));
                } else if (column == 5 || column == 6) {
                    c.setFont(new Font("Segoe UI", Font.BOLD, 12));
                } else {
                    c.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                }

                if (column == 6 && value instanceof Number) {
                    c.setText(String.format("BDT %.2f", ((Number) value).doubleValue()));
                }

                if (isSelected) {
                    c.setBackground(isDark ? new Color(37, 99, 235, 190) : new Color(186, 214, 248));
                    c.setForeground(isDark ? Color.WHITE : new Color(15, 23, 42));
                } else {
                    Color rowBg = isDark
                            ? (row % 2 == 0 ? ThemeManager.tableBg() : ThemeManager.tableAltRow())
                            : (row % 2 == 0 ? ASH_TABLE_EVEN : ASH_TABLE_ODD);
                    c.setBackground(rowBg);
                    if (column == 1) {
                        if ("EXPIRED".equals(currentStatus)) {
                            c.setForeground(isDark ? new Color(248, 113, 113) : new Color(159, 18, 57));
                        } else if ("EXPIRING SOON".equals(currentStatus)) {
                            c.setForeground(isDark ? new Color(251, 191, 36) : new Color(146, 64, 14));
                        } else {
                            c.setForeground(isDark ? ThemeManager.textPrimary() : new Color(15, 23, 42));
                        }
                    } else {
                        c.setForeground(isDark ? ThemeManager.textPrimary() : new Color(30, 41, 59));
                    }
                }

                if (column == 7) {
                    c.setText("");
                }
                return c;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (currentCol == 7) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    Color pillBg;
                    Color pillFg;
                    String badgeText;

                    if ("EXPIRED".equals(currentStatus)) {
                        pillBg = new Color(254, 205, 211);
                        pillFg = new Color(159, 18, 57);
                        badgeText = "Expired";
                    } else if ("EXPIRING SOON".equals(currentStatus)) {
                        pillBg = new Color(253, 230, 138);
                        pillFg = new Color(146, 64, 14);
                        badgeText = "Expiring Soon";
                    } else {
                        pillBg = new Color(209, 250, 229);
                        pillFg = new Color(6, 95, 70);
                        badgeText = "Valid";
                    }

                    if (rowSelected) {
                        pillBg = ThemeManager.accentPrimary();
                        pillFg = Color.WHITE;
                    }

                    Font badgeFont = new Font("Segoe UI", Font.BOLD, 11);
                    g2.setFont(badgeFont);
                    FontMetrics fm = g2.getFontMetrics();
                    int textW = fm.stringWidth(badgeText);
                    int pillW = textW + 16;
                    int pillH = 22;
                    int px = 10;
                    int py = (getHeight() - pillH) / 2;

                    g2.setColor(pillBg);
                    g2.fill(new RoundRectangle2D.Float(px, py, pillW, pillH, 22, 22));

                    g2.setColor(pillFg);
                    int tx = px + (pillW - textW) / 2;
                    int ty = py + ((pillH - fm.getHeight()) / 2) + fm.getAscent();
                    g2.drawString(badgeText, tx, ty);

                    g2.dispose();
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(fefoTable);
        tableScroll.setOpaque(!dark);
        tableScroll.setBorder(new LineBorder(dark ? ThemeManager.borderCrisp() : ASH_BORDER, 1, true));
        tableScroll.getViewport().setOpaque(!dark);
        tableScroll.getViewport().setBackground(dark ? ThemeManager.tableBg() : ASH_TABLE_EVEN);

        JPanel dispenseBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        dispenseBar.setOpaque(false);

        JLabel lblMed = new JLabel("Medicine:");
        lblMed.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblMed.setForeground(ThemeManager.textPrimary());
        dispenseBar.add(lblMed);

        IosCircleComboBox<MedicineItem> medPillBox = new IosCircleComboBox<>();
        medPillBox.setPreferredSize(new Dimension(265, 40));
        medPillBox.setOpaque(false);
        cmbMedicine = medPillBox.getComboBox();
        stylePillComboBox(cmbMedicine, medPillBox, dark);
        dispenseBar.add(medPillBox);

        JLabel lblQty = new JLabel("Qty:");
        lblQty.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblQty.setForeground(ThemeManager.textPrimary());
        dispenseBar.add(lblQty);

        IosCircleTextField qtyPillBox = new IosCircleTextField(6, SwingConstants.CENTER);
        qtyPillBox.setPreferredSize(new Dimension(86, 40));
        txtDispenseQty = qtyPillBox.getTextField();
        if (dark) {
            qtyPillBox.setBackground(ThemeManager.searchDarkBg());
            txtDispenseQty.setOpaque(false);
            txtDispenseQty.setBackground(new Color(0, 0, 0, 0));
            txtDispenseQty.setForeground(ThemeManager.textPrimary());
            txtDispenseQty.setCaretColor(ThemeManager.textPrimary());
        }
        dispenseBar.add(qtyPillBox);

        LiquidGlassPillButton btnSellFefo = new LiquidGlassPillButton(
                "Sell (FEFO)",
                ThemeManager.accentPrimary(),
                ThemeManager.accentHover(),
                Color.WHITE
        );
        btnSellFefo.addActionListener(e -> dispenseFefoWithInvoice());
        dispenseBar.add(btnSellFefo);

        if (isAdmin()) {
            LiquidGlassPillButton btnDispose = new LiquidGlassPillButton(
                    "Dispose Batch",
                    new Color(220, 38, 38),
                    new Color(185, 28, 28),
                    Color.WHITE
            );
            btnDispose.addActionListener(e -> disposeSelectedBatch());
            dispenseBar.add(btnDispose);
        }

        tableCard.add(tableTop, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        tableCard.add(dispenseBar, BorderLayout.SOUTH);

        center.add(upperSection, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);

        return center;
    }

    private JPanel createFiveCardItem(String title, JLabel countLabel, Color iconColor, String filter, String iconType) {
        GlassPanel card = createThemedGlassPanel(18, true, null, new Insets(10, 10, 10, 10));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        VectorLogoBadge logoBadge = new VectorLogoBadge(iconColor, iconType);
        logoBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblTitle = new JLabel(title, SwingConstants.CENTER);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTitle.setForeground(ThemeManager.textPrimary());
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblTitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));

        countLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        countLabel.setForeground(iconColor);
        countLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        countLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        card.add(Box.createVerticalGlue());
        card.add(logoBadge);
        card.add(Box.createVerticalStrut(4));
        card.add(lblTitle);
        card.add(countLabel);
        card.add(Box.createVerticalGlue());

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                activeStatusFilter = filter;
                applyFilters();
            }
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createRightSidebar() {
        GlassPanel right = createThemedGlassPanel(24, false, new BorderLayout(0, 10), new Insets(18, 16, 16, 16));
        right.setPreferredSize(new Dimension(280, 0));

        JPanel topRight = new JPanel();
        topRight.setOpaque(false);
        topRight.setLayout(new BoxLayout(topRight, BoxLayout.Y_AXIS));

        JPanel profileRow = new JPanel(new BorderLayout(10, 0));
        profileRow.setOpaque(false);
        profileRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel avatar = new JLabel(isAdmin() ? "AD" : "SL", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(59, 130, 246), getWidth(), getHeight(), new Color(37, 99, 235)));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        avatar.setForeground(Color.WHITE);

        JPanel userCol = new JPanel();
        userCol.setOpaque(false);
        userCol.setLayout(new BoxLayout(userCol, BoxLayout.Y_AXIS));

        JLabel lblUser = new JLabel(currentUserName);
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblUser.setForeground(ThemeManager.textPrimary());

        JLabel lblSubRole = new JLabel((isAdmin() ? "Owner (Admin)" : "Salesman") + " • Active Shift");
        lblSubRole.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSubRole.setForeground(ThemeManager.textSecondary());

        userCol.add(lblUser);
        userCol.add(lblSubRole);

        profileRow.add(avatar, BorderLayout.WEST);
        profileRow.add(userCol, BorderLayout.CENTER);

        JLabel lblCalTitle = new JLabel("Shift Calendar");
        lblCalTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCalTitle.setForeground(ThemeManager.textPrimary());
        lblCalTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel weekGrid = new JPanel(new GridLayout(1, 5, 6, 0));
        weekGrid.setOpaque(false);
        weekGrid.setPreferredSize(new Dimension(0, 56));
        weekGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        LocalDate today = LocalDate.now();
        if (selectedCalendarDate == null) {
            selectedCalendarDate = today;
        }

        List<CalendarDayButton> dayButtons = new ArrayList<>();

        for (int i = -2; i <= 2; i++) {
            LocalDate d = today.plusDays(i);
            CalendarDayButton dayBtn = new CalendarDayButton(d, d.equals(selectedCalendarDate));
            dayBtn.addActionListener(e -> {
                selectedCalendarDate = d;
                for (CalendarDayButton b : dayButtons) {
                    b.setSelectedDate(b.getDate().equals(d));
                }
                showSalesForDate(d);
            });
            dayButtons.add(dayBtn);
            weekGrid.add(dayBtn);
        }

        JLabel lblListTitle = new JLabel("Priority Expiry Watchlist", SwingConstants.CENTER);
        lblListTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblListTitle.setForeground(ThemeManager.textPrimary());
        lblListTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblListTitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        topRight.add(profileRow);
        topRight.add(Box.createVerticalStrut(12));
        topRight.add(lblCalTitle);
        topRight.add(Box.createVerticalStrut(6));
        topRight.add(weekGrid);
        topRight.add(Box.createVerticalStrut(12));
        topRight.add(lblListTitle);

        alertsListPanel = new JPanel();
        alertsListPanel.setOpaque(false);
        alertsListPanel.setLayout(new BoxLayout(alertsListPanel, BoxLayout.Y_AXIS));

        JScrollPane alertScroll = new JScrollPane(alertsListPanel);
        alertScroll.setOpaque(false);
        alertScroll.getViewport().setOpaque(false);
        alertScroll.setBorder(null);

        JPanel bottomRight = new JPanel();
        bottomRight.setOpaque(false);
        bottomRight.setLayout(new BoxLayout(bottomRight, BoxLayout.Y_AXIS));

        JLabel lblQuickTitle = new JLabel(isAdmin() ? "Owner Quick Views" : "Salesman Quick Views");
        lblQuickTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblQuickTitle.setForeground(ThemeManager.textPrimary());
        lblQuickTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel quickGrid = new JPanel(new GridLayout(1, 3, 6, 0));
        quickGrid.setOpaque(false);
        quickGrid.setPreferredSize(new Dimension(0, 74));
        quickGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));

        if (isAdmin()) {
            quickGrid.add(createMiniActionCard("All Sales", "All Sales Today"));
            quickGrid.add(createMiniActionCard("Monthly", "Monthly Sales"));
            quickGrid.add(createMiniActionCard("Disposals", "Disposal Logs"));
        } else {
            quickGrid.add(createMiniActionCard("My Sales", "My Sales Today"));
            quickGrid.add(createMiniActionCard("Monthly", "Monthly Sales"));
            quickGrid.add(createMiniActionCard("Stock List", "Stock Status"));
        }

        bottomRight.add(lblQuickTitle);
        bottomRight.add(Box.createVerticalStrut(6));
        bottomRight.add(quickGrid);

        right.add(topRight, BorderLayout.NORTH);
        right.add(alertScroll, BorderLayout.CENTER);
        right.add(bottomRight, BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(right, BorderLayout.CENTER);
        return wrapper;
    }

    private static class CalendarDayButton extends JButton {
        private final LocalDate date;
        private boolean selectedDate;
        private boolean hovered = false;

        CalendarDayButton(LocalDate date, boolean selectedDate) {
            this.date = date;
            this.selectedDate = selectedDate;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setLayout(new GridLayout(2, 1, 0, 1));
            setBorder(new EmptyBorder(6, 2, 6, 2));

            JLabel dn = new JLabel(date.getDayOfWeek().toString().substring(0, 3), SwingConstants.CENTER);
            dn.setFont(new Font("Segoe UI", Font.PLAIN, 10));

            JLabel dd = new JLabel(String.valueOf(date.getDayOfMonth()), SwingConstants.CENTER);
            dd.setFont(new Font("Segoe UI", Font.BOLD, 13));

            add(dn);
            add(dd);
            refreshLabelColors();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        LocalDate getDate() {
            return date;
        }

        void setSelectedDate(boolean selectedDate) {
            this.selectedDate = selectedDate;
            refreshLabelColors();
            repaint();
        }

        private void refreshLabelColors() {
            Component[] ch = getComponents();
            if (ch.length >= 2) {
                ch[0].setForeground(selectedDate ? new Color(219, 234, 254) : ThemeManager.textSecondary());
                ch[1].setForeground(selectedDate ? Color.WHITE : ThemeManager.textPrimary());
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            float pad = 1.5f;
            float arc = 14f;
            RoundRectangle2D shape = new RoundRectangle2D.Float(pad, pad, w - pad * 2f, h - pad * 2f, arc, arc);

            boolean dark = ThemeManager.isDarkMode();

            g2.setColor(dark ? new Color(0, 0, 0, 55) : new Color(30, 41, 59, hovered ? 36 : 22));
            g2.fill(new RoundRectangle2D.Float(pad + 1f, pad + 2f, w - pad * 2f, h - pad * 2f, arc, arc));

            if (selectedDate) {
                g2.setPaint(new GradientPaint(0, pad, ThemeManager.accentPrimary(), 0, h - pad, ThemeManager.accentHover()));
                g2.fill(shape);
                g2.setColor(new Color(191, 219, 254, 180));
                g2.setStroke(new BasicStroke(1.1f));
                g2.draw(shape);
            } else {
                Color baseFill = dark
                        ? (hovered ? new Color(46, 52, 66, 225) : ThemeManager.surfaceSubtle())
                        : (hovered ? new Color(238, 243, 250, 240) : new Color(216, 223, 233));
                g2.setColor(baseFill);
                g2.fill(shape);

                Color borderCol = dark
                        ? new Color(255, 255, 255, hovered ? 85 : 42)
                        : new Color(255, 255, 255, hovered ? 215 : 155);
                g2.setColor(borderCol);
                g2.setStroke(new BasicStroke(1.1f));
                g2.draw(shape);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    private String findDateColumn(Set<String> salesCols) {
        for (String candidate : CANDIDATE_DATE_COLS) {
            if (salesCols.contains(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private void loadSalesIntoModel(LocalDate targetDate, YearMonth targetMonth,
                                    DefaultTableModel model, double[] totalOut, int[] countOut) throws SQLException {
        model.setRowCount(0);
        double totalSales = 0.0;
        int count = 0;

        try (Connection conn = DBConnection.getConnection()) {
            Set<String> salesCols = getTableColumns(conn, "sales");

            String idCol = salesCols.contains("sale_id") ? "sale_id"
                    : salesCols.contains("id") ? "id" : null;
            String invCol = salesCols.contains("invoice_number") ? "invoice_number"
                    : salesCols.contains("invoice_no") ? "invoice_no" : null;
            String amtCol = salesCols.contains("grand_total") ? "grand_total"
                    : salesCols.contains("total_amount") ? "total_amount"
                    : salesCols.contains("total_price") ? "total_price" : null;
            String dateCol = findDateColumn(salesCols);
            String staffCol = salesCols.contains("served_by") ? "served_by"
                    : salesCols.contains("sold_by") ? "sold_by"
                    : salesCols.contains("user_id") ? "user_id" : null;

            StringBuilder sql = new StringBuilder("SELECT ");
            sql.append(idCol != null ? idCol : "1").append(" AS s_id, ");
            sql.append(invCol != null ? invCol : "''").append(" AS s_inv, ");
            sql.append(amtCol != null ? amtCol : "0").append(" AS s_amt, ");
            sql.append(dateCol != null ? ("CAST(" + dateCol + " AS CHAR)") : "NULL").append(" AS s_dt ");
            sql.append("FROM sales WHERE 1=1 ");

            List<Object> params = new ArrayList<>();
            if (dateCol != null) {
                if (targetDate != null) {
                    sql.append("AND ").append(dateCol).append(" IS NOT NULL AND DATE(").append(dateCol).append(") = ? ");
                    params.add(java.sql.Date.valueOf(targetDate));
                } else if (targetMonth != null) {
                    sql.append("AND ").append(dateCol).append(" IS NOT NULL ")
                            .append("AND YEAR(").append(dateCol).append(") = ? ")
                            .append("AND MONTH(").append(dateCol).append(") = ? ");
                    params.add(targetMonth.getYear());
                    params.add(targetMonth.getMonthValue());
                }
            } else {
                sql.append("AND 1=0 ");
            }

            if (!isAdmin() && staffCol != null) {
                sql.append("AND ").append(staffCol).append(" = ? ");
                params.add(currentUserId);
            }

            sql.append("ORDER BY 1 DESC");

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    Object p = params.get(i);
                    if (p instanceof java.sql.Date) pstmt.setDate(i + 1, (java.sql.Date) p);
                    else if (p instanceof Integer) pstmt.setInt(i + 1, (Integer) p);
                    else pstmt.setObject(i + 1, p);
                }

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        count++;
                        Object sid = rs.getObject("s_id");
                        String inv = rs.getString("s_inv");
                        if (inv == null || inv.trim().isEmpty()) {
                            inv = "SALE-" + sid;
                        }
                        double amt = rs.getDouble("s_amt");
                        totalSales += amt;
                        String dtStr = rs.getString("s_dt");
                        String fallback = targetDate != null ? targetDate.toString() : targetMonth.toString();
                        model.addRow(new Object[]{
                                sid,
                                inv,
                                String.format("BDT %.2f", amt),
                                dtStr != null ? dtStr : fallback
                        });
                    }
                }
            }
        }

        totalOut[0] = totalSales;
        countOut[0] = count;
    }

    private void showSalesForDate(LocalDate targetDate) {
        DefaultTableModel dayModel = new DefaultTableModel(
                new String[]{"Sale ID", "Invoice No", "Total (BDT)", "Time / Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        double[] totalOut = new double[1];
        int[] countOut = new int[1];

        try {
            loadSalesIntoModel(targetDate, null, dayModel, totalOut, countOut);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Could not load sales for " + targetDate + ": " + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        double totalSales = totalOut[0];
        int count = countOut[0];

        JDialog dlg = new JDialog(this, "Sales on " + targetDate, true);
        dlg.setSize(680, 420);
        dlg.setLocationRelativeTo(this);

        boolean dark = ThemeManager.isDarkMode();
        JPanel bg = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), getHeight(), new Color(8, 13, 24)));
                } else {
                    g2.setPaint(new GradientPaint(0, 0, ASH_BG_TOP, getWidth(), getHeight(), ASH_BG_BOTTOM));
                }
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        bg.setBorder(new EmptyBorder(14, 16, 14, 16));

        GlassPanel topCard = createThemedGlassPanel(16, false, new BorderLayout(), new Insets(12, 16, 12, 16));
        String dateLabel = targetDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy (EEEE)"));
        JLabel lblHead = new JLabel((isAdmin() ? "All Sales • " : "My Sales • ") + dateLabel);
        lblHead.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblHead.setForeground(ThemeManager.textPrimary());

        JLabel lblSummary = new JLabel(String.format("Total: BDT %.2f  (%d %s)", totalSales, count, count == 1 ? "sale" : "sales"));
        lblSummary.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSummary.setForeground(dark ? new Color(147, 197, 253) : new Color(30, 58, 138));

        topCard.add(lblHead, BorderLayout.WEST);
        topCard.add(lblSummary, BorderLayout.EAST);

        GlassPanel tblCard = createThemedGlassPanel(16, false, new BorderLayout(), new Insets(8, 10, 8, 10));
        JTable t = new JTable(dayModel);
        t.setRowHeight(32);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tblCard.add(new JScrollPane(t), BorderLayout.CENTER);

        GlassPanel botCard = createThemedGlassPanel(16, false, new BorderLayout(), new Insets(8, 14, 8, 14));
        IosCornerButton btnClose = new IosCornerButton("Close", 7f, ThemeManager.accentPrimary(), ThemeManager.accentHover(), Color.WHITE);
        btnClose.addActionListener(e -> dlg.dispose());
        botCard.add(btnClose, BorderLayout.EAST);

        bg.add(topCard, BorderLayout.NORTH);
        bg.add(tblCard, BorderLayout.CENTER);
        bg.add(botCard, BorderLayout.SOUTH);

        ThemeManager.applyTheme(bg);
        applyAshBodyOverrides(bg);
        dlg.setContentPane(bg);
        dlg.setVisible(true);
    }

    private void showMonthlySalesDialog() {
        DefaultTableModel monthModel = new DefaultTableModel(
                new String[]{"Sale ID", "Invoice No", "Total (BDT)", "Time / Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JDialog dlg = new JDialog(this, "Monthly Sales Report", true);
        dlg.setSize(720, 450);
        dlg.setLocationRelativeTo(this);

        boolean dark = ThemeManager.isDarkMode();
        JPanel bg = new JPanel(new BorderLayout(0, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), getHeight(), new Color(8, 13, 24)));
                } else {
                    g2.setPaint(new GradientPaint(0, 0, ASH_BG_TOP, getWidth(), getHeight(), ASH_BG_BOTTOM));
                }
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        bg.setBorder(new EmptyBorder(14, 16, 14, 16));

        GlassPanel topCard = createThemedGlassPanel(16, false, new BorderLayout(10, 0), new Insets(12, 16, 12, 16));

        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftHeader.setOpaque(false);

        JLabel lblHead = new JLabel(isAdmin() ? "All Monthly Sales:" : "My Monthly Sales:");
        lblHead.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblHead.setForeground(ThemeManager.textPrimary());

        YearMonth currentYm = YearMonth.now();
        List<YearMonth> monthOptions = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            monthOptions.add(currentYm.minusMonths(i));
        }
        if (!monthOptions.contains(selectedMonth)) {
            monthOptions.add(0, selectedMonth);
        }

        JComboBox<YearMonth> cmbMonth = new JComboBox<>(monthOptions.toArray(new YearMonth[0]));
        cmbMonth.setSelectedItem(selectedMonth);
        cmbMonth.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof YearMonth ym) {
                    lbl.setText(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
                }
                return lbl;
            }
        });

        leftHeader.add(lblHead);
        leftHeader.add(cmbMonth);

        JLabel lblSummary = new JLabel("Total: BDT 0.00  (0 sales)");
        lblSummary.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSummary.setForeground(dark ? new Color(147, 197, 253) : new Color(30, 58, 138));

        topCard.add(leftHeader, BorderLayout.WEST);
        topCard.add(lblSummary, BorderLayout.EAST);

        Runnable reloadMonth = () -> {
            YearMonth chosen = (YearMonth) cmbMonth.getSelectedItem();
            if (chosen == null) chosen = YearMonth.now();
            selectedMonth = chosen;
            double[] tOut = new double[1];
            int[] cOut = new int[1];
            try {
                loadSalesIntoModel(null, chosen, monthModel, tOut, cOut);
                lblSummary.setText(String.format("Total: BDT %.2f  (%d %s)",
                        tOut[0], cOut[0], cOut[0] == 1 ? "sale" : "sales"));
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        dlg,
                        "Could not load monthly sales for " + chosen + ": " + ex.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        };

        cmbMonth.addActionListener(e -> reloadMonth.run());
        reloadMonth.run();

        GlassPanel tblCard = createThemedGlassPanel(16, false, new BorderLayout(), new Insets(8, 10, 8, 10));
        JTable t = new JTable(monthModel);
        t.setRowHeight(32);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tblCard.add(new JScrollPane(t), BorderLayout.CENTER);

        GlassPanel botCard = createThemedGlassPanel(16, false, new BorderLayout(), new Insets(8, 14, 8, 14));
        IosCornerButton btnClose = new IosCornerButton("Close", 7f, ThemeManager.accentPrimary(), ThemeManager.accentHover(), Color.WHITE);
        btnClose.addActionListener(e -> dlg.dispose());
        botCard.add(btnClose, BorderLayout.EAST);

        bg.add(topCard, BorderLayout.NORTH);
        bg.add(tblCard, BorderLayout.CENTER);
        bg.add(botCard, BorderLayout.SOUTH);

        ThemeManager.applyTheme(bg);
        applyAshBodyOverrides(bg);
        dlg.setContentPane(bg);
        dlg.setVisible(true);
    }

    private JPanel createMiniActionCard(String label, String actionTarget) {
        GlassPanel mini = createThemedGlassPanel(14, true, null, new Insets(6, 4, 6, 4));
        mini.setLayout(new BoxLayout(mini, BoxLayout.Y_AXIS));
        mini.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel t = new JLabel(label, SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 10));
        t.setForeground(ThemeManager.textPrimary());
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        t.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));

        JLabel action = new JLabel("Open", SwingConstants.CENTER);
        action.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        action.setForeground(ThemeManager.textSecondary());
        action.setAlignmentX(Component.CENTER_ALIGNMENT);
        action.setMaximumSize(new Dimension(Integer.MAX_VALUE, 15));

        mini.add(Box.createVerticalGlue());
        mini.add(t);
        mini.add(Box.createVerticalStrut(2));
        mini.add(action);
        mini.add(Box.createVerticalGlue());

        mini.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMenuClick(actionTarget);
            }
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(mini, BorderLayout.CENTER);
        return wrapper;
    }

    private void applyFilters() {
        String q = txtSearch.getText().trim();
        List<RowFilter<Object, Object>> list = new ArrayList<>();
        if (!q.isEmpty()) {
            list.add(RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
        }
        if (!"ALL".equals(activeStatusFilter)) {
            list.add(RowFilter.regexFilter("^" + activeStatusFilter + "$", 7));
        }
        rowSorter.setRowFilter(list.isEmpty() ? null : RowFilter.andFilter(list));
    }

    private void loadMedicinesCombo() {
        cmbMedicine.removeAllItems();
        String sql =
                "SELECT m.medicine_id, m.brand_name, m.generic_name " +
                        "FROM medicines m " +
                        "LEFT JOIN batches b ON m.medicine_id = b.medicine_id AND b.quantity_in_stock > 0 AND b.expiry_date >= CURDATE() " +
                        "GROUP BY m.medicine_id, m.brand_name, m.generic_name " +
                        "ORDER BY MAX(CASE WHEN b.batch_id IS NOT NULL THEN 1 ELSE 0 END) DESC, m.brand_name ASC, m.medicine_id ASC";

        Set<String> seenBrands = new HashSet<>();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String brand = rs.getString("brand_name");
                String key = brand.trim().toLowerCase(Locale.ROOT);
                if (seenBrands.add(key)) {
                    cmbMedicine.addItem(new MedicineItem(
                            rs.getInt("medicine_id"),
                            brand,
                            rs.getString("generic_name")
                    ));
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading medicines: " + e.getMessage());
        }
    }

    private void refreshAllData() {
        tableModel.setRowCount(0);
        alertsListPanel.removeAll();

        int validCnt = 0;
        int soonCnt = 0;
        int expiredCnt = 0;
        int totalBatches = 0;

        String sql =
                "SELECT b.batch_id, m.brand_name, m.generic_name, b.batch_number, b.expiry_date, " +
                        "b.quantity_in_stock, b.selling_price " +
                        "FROM batches b " +
                        "JOIN medicines m ON b.medicine_id = m.medicine_id " +
                        "WHERE b.quantity_in_stock > 0 " +
                        "ORDER BY b.expiry_date ASC";

        LocalDate today = LocalDate.now();

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                totalBatches++;
                LocalDate exp = rs.getDate("expiry_date").toLocalDate();
                long days = ChronoUnit.DAYS.between(today, exp);
                String brand = rs.getString("brand_name");
                String batchNo = rs.getString("batch_number");
                int stock = rs.getInt("quantity_in_stock");

                String status;
                if (days < 0) {
                    status = "EXPIRED";
                    expiredCnt++;
                    addWatchlistRow(brand + " • " + batchNo, "Expired " + exp + " (Do not sell)", new Color(239, 68, 68));
                } else if (days <= 30) {
                    status = "EXPIRING SOON";
                    soonCnt++;
                    addWatchlistRow(brand + " • " + batchNo, "Sell First • " + days + "d left (" + stock + ")", new Color(245, 158, 11));
                } else {
                    status = "VALID";
                    validCnt++;
                }

                tableModel.addRow(new Object[]{
                        rs.getInt("batch_id"),
                        brand,
                        rs.getString("generic_name"),
                        batchNo,
                        exp.toString(),
                        stock,
                        rs.getDouble("selling_price"),
                        status
                });
            }

            String lowSql =
                    "SELECT COUNT(*) AS low_cnt FROM medicines m " +
                            "WHERE (SELECT COALESCE(SUM(b.quantity_in_stock), 0) FROM batches b " +
                            "WHERE b.medicine_id = m.medicine_id AND b.expiry_date >= CURDATE()) <= m.min_reorder_level";
            try (ResultSet lrs = stmt.executeQuery(lowSql)) {
                if (lrs.next()) {
                    lblCatLow.setText(String.valueOf(lrs.getInt("low_cnt")));
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage());
        }

        lblCatValid.setText(String.valueOf(validCnt));
        lblCatSoon.setText(String.valueOf(soonCnt));
        lblCatExpired.setText(String.valueOf(expiredCnt));
        lblCatTotal.setText(String.valueOf(totalBatches));

        alertsListPanel.revalidate();
        alertsListPanel.repaint();
        applyFilters();
    }

    private void addWatchlistRow(String title, String sub, Color dotColor) {
        WatchlistButtonRow row = new WatchlistButtonRow(title, sub, dotColor);
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                String medKeyword = title.split("•")[0].trim();
                txtSearch.setText(medKeyword);
                applyFilters();
            }
        });
        alertsListPanel.add(row);
        alertsListPanel.add(Box.createVerticalStrut(4));
    }

    private static class WatchlistButtonRow extends JPanel {
        private final String title;
        private final String sub;
        private final Color dotColor;
        private boolean hovered = false;
        private float hoverAnim = 0f;

        WatchlistButtonRow(String title, String sub, Color dotColor) {
            this.title = title;
            this.sub = sub;
            this.dotColor = dotColor;
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(224, 66));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });

            javax.swing.Timer timer = new javax.swing.Timer(10, e -> {
                float target = hovered ? 1f : 0f;
                float diff = target - hoverAnim;
                if (Math.abs(diff) > 0.005f) {
                    hoverAnim += diff * 0.26f;
                    repaint();
                } else if (hoverAnim != target) {
                    hoverAnim = target;
                    repaint();
                }
            });
            timer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean dark = ThemeManager.isDarkMode();

            float safePadX = 11f;
            float safePadY = 7f;
            float baseW = Math.max(10f, w - safePadX * 2f);
            float baseH = Math.max(10f, h - safePadY * 2f);
            float arc = 18f;

            float scale = 1.0f + (hoverAnim * 0.09f);
            float cx = safePadX + baseW / 2f;
            float cy = safePadY + baseH / 2f;

            RoundRectangle2D baseShape = new RoundRectangle2D.Float(safePadX, safePadY, baseW, baseH, arc, arc);

            AffineTransform oldTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.scale(scale, scale);
            g2.translate(-cx, -cy);

            int shadowAlpha = dark ? (46 + Math.round(hoverAnim * 34)) : (20 + Math.round(hoverAnim * 24));
            g2.setColor(dark ? new Color(0, 0, 0, shadowAlpha) : new Color(30, 41, 59, shadowAlpha));
            g2.fill(new RoundRectangle2D.Float(safePadX + 1.5f, safePadY + 2.5f, baseW, baseH, arc, arc));

            Color c1 = !dark
                    ? blend(new Color(238, 242, 248, 235), new Color(250, 252, 255, 252), hoverAnim)
                    : blend(new Color(34, 37, 42, 155), new Color(56, 61, 70, 200), hoverAnim);
            Color c2 = !dark
                    ? blend(new Color(221, 228, 238, 225), new Color(236, 242, 250, 248), hoverAnim)
                    : blend(new Color(20, 22, 25, 165), new Color(36, 40, 46, 205), hoverAnim);

            g2.setPaint(new GradientPaint(0, safePadY, c1, 0, safePadY + baseH, c2));
            g2.fill(baseShape);

            int borderAlpha = !dark ? (145 + Math.round(hoverAnim * 85)) : (65 + Math.round(hoverAnim * 70));
            g2.setColor(new Color(255, 255, 255, borderAlpha));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(baseShape);

            g2.setTransform(oldTx);

            int dotSize = 8;
            int dotX = Math.round(safePadX + 14f);
            int dotY = (h - dotSize) / 2;
            g2.setColor(dotColor);
            g2.fillOval(dotX, dotY, dotSize, dotSize);

            int textX = dotX + dotSize + 10;
            Font titleFont = new Font("Segoe UI", Font.BOLD, 12);
            Font subFont = new Font("Segoe UI", Font.PLAIN, 11);

            g2.setFont(titleFont);
            FontMetrics fmTitle = g2.getFontMetrics();
            g2.setFont(subFont);
            FontMetrics fmSub = g2.getFontMetrics();

            int gap = 2;
            int totalTextH = fmTitle.getHeight() + gap + fmSub.getHeight();
            int startY = (h - totalTextH) / 2;

            g2.setFont(titleFont);
            g2.setColor(ThemeManager.textPrimary());
            g2.drawString(title, textX, startY + fmTitle.getAscent());

            g2.setFont(subFont);
            g2.setColor(ThemeManager.textSecondary());
            g2.drawString(sub, textX, startY + fmTitle.getHeight() + gap + fmSub.getAscent());

            g2.dispose();
        }

        private static Color blend(Color a, Color b, float t) {
            float clamped = Math.max(0f, Math.min(1f, t));
            int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped);
            int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
            int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
            int al = Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * clamped);
            return new Color(r, g, bl, al);
        }
    }

    static Set<String> getTableColumns(Connection conn, String tableName) throws SQLException {
        Set<String> cols = new HashSet<>();
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, tableName, null)) {
            while (rs.next()) {
                cols.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
        }
        if (cols.isEmpty()) {
            try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, tableName.toUpperCase(Locale.ROOT), null)) {
                while (rs.next()) {
                    cols.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
            }
        }
        return cols;
    }

    private String buildUsersQuery(Connection conn) throws SQLException {
        Set<String> userCols = getTableColumns(conn, "users");
        List<String> selectCols = new ArrayList<>();

        if (userCols.contains("user_id")) selectCols.add("user_id");
        else if (userCols.contains("id")) selectCols.add("id");

        if (userCols.contains("full_name")) selectCols.add("full_name");
        else if (userCols.contains("name")) selectCols.add("name");

        if (userCols.contains("username")) selectCols.add("username");
        else if (userCols.contains("user_name")) selectCols.add("user_name");

        if (userCols.contains("email")) selectCols.add("email");

        if (userCols.contains("role")) selectCols.add("role");
        else if (userCols.contains("user_role")) selectCols.add("user_role");

        if (userCols.contains("created_at")) selectCols.add("created_at");

        if (selectCols.isEmpty()) {
            return "SELECT * FROM users";
        }
        String orderCol = selectCols.get(0);
        return "SELECT " + String.join(", ", selectCols) + " FROM users ORDER BY " + orderCol + " DESC";
    }

    private void dispenseFefoWithInvoice() {
        MedicineItem selected = (MedicineItem) cmbMedicine.getSelectedItem();
        if (selected == null) return;

        int neededQty;
        try {
            neededQty = Integer.parseInt(txtDispenseQty.getText().trim());
            if (neededQty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Enter a valid positive quantity!");
            return;
        }

        List<Integer> matchingMedIds = new ArrayList<>();
        String medIdsSql = "SELECT medicine_id FROM medicines WHERE LOWER(TRIM(brand_name)) = LOWER(TRIM(?))";

        Connection conn = null;
        Savepoint sp = null;
        boolean finished = false;

        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            sp = conn.setSavepoint("BeforeSale");

            try (PreparedStatement medStmt = conn.prepareStatement(medIdsSql)) {
                medStmt.setString(1, selected.brandName);
                try (ResultSet mrs = medStmt.executeQuery()) {
                    while (mrs.next()) {
                        matchingMedIds.add(mrs.getInt("medicine_id"));
                    }
                }
            }
            if (matchingMedIds.isEmpty()) {
                matchingMedIds.add(selected.id);
            }

            String placeholders = String.join(", ", Collections.nCopies(matchingMedIds.size(), "?"));
            String selectSql =
                    "SELECT batch_id, batch_number, quantity_in_stock, selling_price " +
                            "FROM batches " +
                            "WHERE medicine_id IN (" + placeholders + ") AND quantity_in_stock > 0 AND expiry_date >= CURDATE() " +
                            "ORDER BY expiry_date ASC FOR UPDATE";

            Set<String> salesCols = getTableColumns(conn, "sales");
            Set<String> itemCols = getTableColumns(conn, "sale_items");

            int saleId;
            String invoiceNumber;
            double totalBill;
            List<SaleLine> lines;

            try (PreparedStatement selStmt = conn.prepareStatement(selectSql)) {
                for (int i = 0; i < matchingMedIds.size(); i++) {
                    selStmt.setInt(i + 1, matchingMedIds.get(i));
                }
                ResultSet rs = selStmt.executeQuery();

                int remaining = neededQty;
                totalBill = 0.0;
                lines = new ArrayList<>();

                while (rs.next() && remaining > 0) {
                    int batchId = rs.getInt("batch_id");
                    String batchNo = rs.getString("batch_number");
                    int available = rs.getInt("quantity_in_stock");
                    double price = rs.getDouble("selling_price");

                    int deduct = Math.min(available, remaining);
                    double lineTotal = deduct * price;
                    totalBill += lineTotal;
                    lines.add(new SaleLine(batchId, batchNo, deduct, price, lineTotal));
                    remaining -= deduct;
                }

                if (remaining > 0) {
                    conn.rollback(sp);
                    conn.commit();
                    finished = true;
                    JOptionPane.showMessageDialog(this, "Insufficient valid stock! Short by: " + remaining,
                            "Stock Warning", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                invoiceNumber = "INV-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
                saleId = insertSaleRecord(conn, salesCols, invoiceNumber, totalBill);

                if (saleId > 0) {
                    if (salesCols.contains("invoice_number")) {
                        invoiceNumber = String.format("INV-%s-%04d",
                                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")), saleId);
                        try (PreparedStatement updInv = conn.prepareStatement("UPDATE sales SET invoice_number = ? WHERE sale_id = ?")) {
                            updInv.setString(1, invoiceNumber);
                            updInv.setInt(2, saleId);
                            updInv.executeUpdate();
                        }
                    }

                    insertSaleItems(conn, itemCols, saleId, lines);
                }
            }

            InvoiceRecord record = new InvoiceRecord(
                    saleId,
                    invoiceNumber,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    currentUserName,
                    selected.brandName,
                    selected.genericName,
                    neededQty,
                    totalBill,
                    lines
            );

            boolean printedAndConfirmed = new InvoicePdfDialog(this, record).showAndWaitForPdf();

            if (printedAndConfirmed) {
                conn.commit();
                finished = true;
                txtDispenseQty.setText("");
                refreshAllData();
            } else {
                conn.rollback(sp);
                restoreBatchStock(conn, lines);
                conn.commit();
                finished = true;
                refreshAllData();
                JOptionPane.showMessageDialog(
                        this,
                        "Invoice was not printed. Sale has been cancelled and stock restored.",
                        "Sale Cancelled",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    if (sp != null) conn.rollback(sp);
                    else conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            JOptionPane.showMessageDialog(this, "Transaction failed: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    if (!finished) conn.rollback();
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private void restoreBatchStock(Connection conn, List<SaleLine> lines) throws SQLException {
        String sql = "UPDATE batches SET quantity_in_stock = quantity_in_stock + ? WHERE batch_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            for (SaleLine line : lines) {
                pstmt.setInt(1, line.qty);
                pstmt.setInt(2, line.batchId);
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }

    private int insertSaleRecord(Connection conn, Set<String> salesCols, String invoiceNumber, double totalBill) throws SQLException {
        List<String> colNames = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        List<String> rawExpressions = new ArrayList<>();

        if (salesCols.contains("invoice_number")) {
            colNames.add("invoice_number");
            rawExpressions.add("?");
            params.add(invoiceNumber);
        }
        if (salesCols.contains("grand_total")) {
            colNames.add("grand_total");
            rawExpressions.add("?");
            params.add(totalBill);
        } else if (salesCols.contains("total_amount")) {
            colNames.add("total_amount");
            rawExpressions.add("?");
            params.add(totalBill);
        } else if (salesCols.contains("total_price")) {
            colNames.add("total_price");
            rawExpressions.add("?");
            params.add(totalBill);
        }
        if (salesCols.contains("served_by")) {
            colNames.add("served_by");
            rawExpressions.add("?");
            params.add(currentUserId);
        } else if (salesCols.contains("sold_by")) {
            colNames.add("sold_by");
            rawExpressions.add("?");
            params.add(currentUserId);
        } else if (salesCols.contains("user_id")) {
            colNames.add("user_id");
            rawExpressions.add("?");
            params.add(currentUserId);
        }

        String dateCol = findDateColumn(salesCols);
        if (dateCol != null) {
            colNames.add(dateCol);
            rawExpressions.add("CURRENT_TIMESTAMP");
        }

        String sql;
        if (colNames.isEmpty()) {
            sql = "INSERT INTO sales () VALUES ()";
        } else {
            String joinedCols = String.join(", ", colNames);
            String joinedExprs = String.join(", ", rawExpressions);
            sql = "INSERT INTO sales (" + joinedCols + ") VALUES (" + joinedExprs + ")";
        }

        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof String) pstmt.setString(i + 1, (String) p);
                else if (p instanceof Double) pstmt.setDouble(i + 1, (Double) p);
                else if (p instanceof Integer) pstmt.setInt(i + 1, (Integer) p);
            }
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return -1;
    }

    private void insertSaleItems(Connection conn, Set<String> itemCols, int saleId, List<SaleLine> lines) throws SQLException {
        String qtyCol = itemCols.contains("quantity_sold") ? "quantity_sold"
                : itemCols.contains("quantity") ? "quantity"
                : itemCols.contains("qty") ? "qty"
                : itemCols.contains("sold_qty") ? "sold_qty"
                : null;

        String priceCol = itemCols.contains("unit_price") ? "unit_price"
                : itemCols.contains("selling_price") ? "selling_price"
                : itemCols.contains("price") ? "price"
                : null;

        String subCol = itemCols.contains("subtotal") ? "subtotal"
                : itemCols.contains("line_total") ? "line_total"
                : itemCols.contains("total_price") ? "total_price"
                : null;

        List<String> cols = new ArrayList<>();
        if (itemCols.contains("sale_id")) cols.add("sale_id");
        if (itemCols.contains("batch_id")) cols.add("batch_id");
        if (qtyCol != null) cols.add(qtyCol);
        if (priceCol != null) cols.add(priceCol);
        if (subCol != null) cols.add(subCol);

        if (cols.isEmpty()) return;

        String sql = "INSERT INTO sale_items (" + String.join(", ", cols) + ") VALUES (" +
                String.join(", ", Collections.nCopies(cols.size(), "?")) + ")";

        try (PreparedStatement itemStmt = conn.prepareStatement(sql)) {
            for (SaleLine line : lines) {
                int idx = 1;
                if (itemCols.contains("sale_id")) itemStmt.setInt(idx++, saleId);
                if (itemCols.contains("batch_id")) itemStmt.setInt(idx++, line.batchId);
                if (qtyCol != null) itemStmt.setInt(idx++, line.qty);
                if (priceCol != null) itemStmt.setDouble(idx++, line.unitPrice);
                if (subCol != null) itemStmt.setDouble(idx++, line.lineTotal);
                itemStmt.addBatch();
            }
            itemStmt.executeBatch();
        }
    }

    private void disposeSelectedBatch() {
        int viewRow = fefoTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Select a batch row first!");
            return;
        }

        int modelRow = fefoTable.convertRowIndexToModel(viewRow);
        int batchId = (int) tableModel.getValueAt(modelRow, 0);
        String batchNo = tableModel.getValueAt(modelRow, 3).toString();
        int stock = (int) tableModel.getValueAt(modelRow, 5);

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Dispose " + stock + " units from Batch " + batchNo + " and log to disposal_logs?",
                "Confirm Disposal",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        String insLog = "INSERT INTO disposal_logs (batch_id, disposed_by, quantity_disposed, reason, disposal_date) VALUES (?, ?, ?, 'Expired', CURDATE())";
        String zeroStock = "UPDATE batches SET quantity_in_stock = 0 WHERE batch_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement logStmt = conn.prepareStatement(insLog);
                 PreparedStatement updStmt = conn.prepareStatement(zeroStock)) {

                logStmt.setInt(1, batchId);
                logStmt.setInt(2, currentUserId);
                logStmt.setInt(3, stock);
                logStmt.executeUpdate();

                updStmt.setInt(1, batchId);
                updStmt.executeUpdate();

                conn.commit();
                refreshAllData();
                JOptionPane.showMessageDialog(this, "Batch " + batchNo + " disposed and logged!");
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Disposal error: " + e.getMessage());
        }
    }

    private void openAddBatchDialog() {
        JComboBox<MedicineItem> cmbMed = new JComboBox<>();
        for (int i = 0; i < cmbMedicine.getItemCount(); i++) {
            cmbMed.addItem(cmbMedicine.getItemAt(i));
        }

        JTextField txtBatchNo = new JTextField();
        JTextField txtQty = new JTextField();
        JTextField txtExpiry = new JTextField("2027-12-31");
        JTextField txtBuy = new JTextField("1.00");
        JTextField txtSell = new JTextField("1.50");

        JPanel panel = new JPanel(new GridLayout(6, 2, 8, 8));
        panel.add(new JLabel("Medicine:"));
        panel.add(cmbMed);
        panel.add(new JLabel("Batch Number:"));
        panel.add(txtBatchNo);
        panel.add(new JLabel("Quantity:"));
        panel.add(txtQty);
        panel.add(new JLabel("Expiry (YYYY-MM-DD):"));
        panel.add(txtExpiry);
        panel.add(new JLabel("Purchase Price:"));
        panel.add(txtBuy);
        panel.add(new JLabel("Selling Price:"));
        panel.add(txtSell);

        int res = JOptionPane.showConfirmDialog(this, panel, "Add New Medicine Batch", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        MedicineItem med = (MedicineItem) cmbMed.getSelectedItem();
        if (med == null || txtBatchNo.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Medicine and Batch Number are required!");
            return;
        }

        String sql = "INSERT INTO batches (batch_number, medicine_id, purchase_date, expiry_date, purchase_price, selling_price, quantity_in_stock) " +
                "VALUES (?, ?, CURDATE(), ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, txtBatchNo.getText().trim());
            pstmt.setInt(2, med.id);
            pstmt.setDate(3, java.sql.Date.valueOf(txtExpiry.getText().trim()));
            pstmt.setDouble(4, Double.parseDouble(txtBuy.getText().trim()));
            pstmt.setDouble(5, Double.parseDouble(txtSell.getText().trim()));
            pstmt.setInt(6, Integer.parseInt(txtQty.getText().trim()));
            pstmt.executeUpdate();

            refreshAllData();
            JOptionPane.showMessageDialog(this, "New batch added successfully!");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to add batch: " + ex.getMessage());
        }
    }

    private void showTableModal(String section) {
        if ("My Sales Today".equals(section) || "All Sales Today".equals(section)) {
            selectedCalendarDate = LocalDate.now();
            showSalesForDate(LocalDate.now());
            return;
        }
        if ("Monthly Sales".equals(section)) {
            showMonthlySalesDialog();
            return;
        }

        if (!"Stock Status".equals(section) && !isAdmin()) {
            showAdminOnlyWarning(section);
            return;
        }

        DefaultTableModel modalModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        try (Connection conn = DBConnection.getConnection()) {
            String sql;
            switch (section) {
                case "Stock Status":
                    sql =
                            "SELECT m.brand_name AS Medicine, m.generic_name AS Generic, " +
                                    "COALESCE(SUM(CASE WHEN b.expiry_date >= CURDATE() THEN b.quantity_in_stock ELSE 0 END), 0) AS Available_Stock, " +
                                    "CASE WHEN COALESCE(SUM(CASE WHEN b.expiry_date >= CURDATE() THEN b.quantity_in_stock ELSE 0 END), 0) > 0 " +
                                    "     THEN 'In Stock' ELSE 'Out of Stock' END AS Status " +
                                    "FROM medicines m " +
                                    "LEFT JOIN batches b ON m.medicine_id = b.medicine_id " +
                                    "GROUP BY m.medicine_id, m.brand_name, m.generic_name " +
                                    "ORDER BY Available_Stock ASC, m.brand_name ASC";
                    break;
                case "Medicines":
                    sql = "SELECT medicine_id, brand_name, generic_name, manufacturer, min_reorder_level FROM medicines ORDER BY medicine_id ASC";
                    break;
                case "Suppliers":
                    sql = "SELECT supplier_id, supplier_name, contact_person, phone, address FROM suppliers ORDER BY supplier_id ASC";
                    break;
                case "Disposal Logs":
                    sql = "SELECT disposal_id, batch_id, quantity_disposed, reason, disposal_date FROM disposal_logs ORDER BY disposal_id DESC";
                    break;
                case "Users":
                    sql = buildUsersQuery(conn);
                    break;
                default:
                    sql = "SELECT * FROM medicines";
            }

            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                for (int i = 1; i <= cols; i++) {
                    modalModel.addColumn(meta.getColumnLabel(i));
                }
                while (rs.next()) {
                    Object[] row = new Object[cols];
                    for (int i = 1; i <= cols; i++) {
                        row[i - 1] = rs.getObject(i);
                    }
                    modalModel.addRow(row);
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Could not load " + section + ": " + e.getMessage());
            return;
        }

        JDialog dialog = new JDialog(this, "PharmaGuard - " + section, true);
        dialog.setSize(860, 500);
        dialog.setMinimumSize(new Dimension(700, 380));
        dialog.setLocationRelativeTo(this);

        boolean dark = ThemeManager.isDarkMode();

        JPanel bgPanel = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                if (ThemeManager.isDarkMode()) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), getHeight(), new Color(8, 13, 24)));
                } else {
                    g2.setPaint(new GradientPaint(0, 0, ASH_BG_TOP, getWidth(), getHeight(), ASH_BG_BOTTOM));
                }
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        bgPanel.setBorder(new EmptyBorder(16, 18, 16, 18));

        GlassPanel topCard = createThemedGlassPanel(18, false, new BorderLayout(12, 8), new Insets(14, 18, 14, 18));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("PHARMAGUARD • " + section.toUpperCase(Locale.ROOT));
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(ThemeManager.textPrimary());

        JLabel lblSub = new JLabel("Total Records: " + modalModel.getRowCount() + "   •   3NF Relational View");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(ThemeManager.textSecondary());

        titleBlock.add(lblTitle);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(lblSub);

        IosCircleSearchBar filterBar = createThemedSearchBar();
        filterBar.setPreferredSize(new Dimension(250, 40));
        JTextField txtModalSearch = filterBar.getTextField();

        topCard.add(titleBlock, BorderLayout.WEST);
        topCard.add(filterBar, BorderLayout.EAST);

        GlassPanel tableCard = createThemedGlassPanel(18, false, new BorderLayout(), new Insets(10, 12, 10, 12));

        JTable modalTable = new JTable(modalModel);
        modalTable.setRowHeight(36);
        modalTable.setShowGrid(false);
        modalTable.setIntercellSpacing(new Dimension(0, 0));
        modalTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        modalTable.setOpaque(!dark);
        modalTable.setFillsViewportHeight(true);
        modalTable.setBackground(dark ? ThemeManager.tableBg() : ASH_TABLE_EVEN);
        modalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        TableRowSorter<DefaultTableModel> modalSorter = new TableRowSorter<>(modalModel);
        modalTable.setRowSorter(modalSorter);

        txtModalSearch.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                String q = txtModalSearch.getText().trim();
                modalSorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q)));
                lblSub.setText("Showing: " + modalTable.getRowCount() + " of " + modalModel.getRowCount() + " records   •   3NF Relational View");
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter();
            }
        });

        JTableHeader mHeader = modalTable.getTableHeader();
        mHeader.setPreferredSize(new Dimension(0, 38));
        mHeader.setReorderingAllowed(false);
        mHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                boolean isDark = ThemeManager.isDarkMode();
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setForeground(isDark ? ThemeManager.textPrimary() : new Color(30, 41, 59));
                lbl.setBackground(isDark ? ThemeManager.tableHeaderBg() : ASH_TABLE_HEADER);
                lbl.setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, isDark ? ThemeManager.borderCrisp() : ASH_BORDER),
                        new EmptyBorder(0, 12, 0, 12)
                ));
                return lbl;
            }
        });

        modalTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                boolean isDark = ThemeManager.isDarkMode();
                c.setOpaque(true);
                c.setFont(new Font("Segoe UI", column == 0 || column == 1 ? Font.BOLD : Font.PLAIN, 13));
                c.setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                c.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, isDark ? ThemeManager.borderCrisp() : ASH_BORDER),
                        new EmptyBorder(0, 12, 0, 12)
                ));

                if (isSelected) {
                    c.setBackground(isDark ? new Color(37, 99, 235, 190) : new Color(186, 214, 248));
                    c.setForeground(isDark ? Color.WHITE : new Color(15, 23, 42));
                } else {
                    c.setBackground(isDark
                            ? (row % 2 == 0 ? ThemeManager.tableBg() : ThemeManager.tableAltRow())
                            : (row % 2 == 0 ? ASH_TABLE_EVEN : ASH_TABLE_ODD));
                    c.setForeground(isDark ? ThemeManager.textPrimary() : new Color(30, 41, 59));
                }
                return c;
            }
        });

        JScrollPane sp = new JScrollPane(modalTable);
        sp.setOpaque(!dark);
        sp.setBorder(new LineBorder(dark ? ThemeManager.borderCrisp() : ASH_BORDER, 1, true));
        sp.getViewport().setOpaque(!dark);
        sp.getViewport().setBackground(dark ? ThemeManager.tableBg() : ASH_TABLE_EVEN);
        tableCard.add(sp, BorderLayout.CENTER);

        GlassPanel bottomCard = createThemedGlassPanel(18, false, new BorderLayout(), new Insets(10, 16, 10, 16));

        JLabel lblFooterHint = new JLabel("Tip: Type in the search box to filter rows instantly");
        lblFooterHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblFooterHint.setForeground(ThemeManager.textSecondary());

        IosCornerButton btnClose = new IosCornerButton(
                "Close",
                7f,
                ThemeManager.accentPrimary(),
                ThemeManager.accentHover(),
                Color.WHITE
        );
        btnClose.addActionListener(e -> dialog.dispose());

        bottomCard.add(lblFooterHint, BorderLayout.WEST);
        bottomCard.add(btnClose, BorderLayout.EAST);

        bgPanel.add(topCard, BorderLayout.NORTH);
        bgPanel.add(tableCard, BorderLayout.CENTER);
        bgPanel.add(bottomCard, BorderLayout.SOUTH);

        ThemeManager.applyTheme(bgPanel);
        applyAshBodyOverrides(bgPanel);
        dialog.setContentPane(bgPanel);
        dialog.setVisible(true);
    }

    private static class MedicineItem {
        final int id;
        final String brandName;
        final String genericName;

        MedicineItem(int id, String brandName, String genericName) {
            this.id = id;
            this.brandName = brandName;
            this.genericName = genericName;
        }

        @Override
        public String toString() {
            return brandName + " (" + genericName + ")";
        }
    }
}