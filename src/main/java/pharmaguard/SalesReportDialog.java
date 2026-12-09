package pharmaguard;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class SalesReportDialog extends JDialog {
    private final int currentUserId;
    private final String currentUserName;
    private final boolean isAdmin;

    public SalesReportDialog(Frame owner, int currentUserId, String currentUserName, boolean isAdmin) {
        super(owner, isAdmin
                ? "PharmaGuard - Today's Salesman Medicine Report (Admin)"
                : "PharmaGuard - My Today's Sales (" + currentUserName + ")", true);
        this.currentUserId = currentUserId;
        this.currentUserName = currentUserName;
        this.isAdmin = isAdmin;

        setSize(980, 540);
        setMinimumSize(new Dimension(780, 420));
        setLocationRelativeTo(owner);

        buildUi();
    }

    private void buildUi() {
        int todayInvoices = 0;
        double todayTotal = 0.0;

        DefaultTableModel salesModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        String filterCondition = isAdmin
                ? " WHERE DATE(s.sale_timestamp) = CURDATE() AND LOWER(COALESCE(u.role, 'Salesman')) LIKE '%salesman%' "
                : " WHERE DATE(s.sale_timestamp) = CURDATE() AND s.served_by = ? ";

        String summarySql =
                "SELECT COUNT(DISTINCT s.sale_id) AS invoice_count, " +
                        "       COALESCE(SUM(si.subtotal), 0.00) AS today_total " +
                        "FROM sales s " +
                        "JOIN users u ON s.served_by = u.user_id " +
                        "JOIN sale_items si ON s.sale_id = si.sale_id " +
                        filterCondition;

        String detailSql =
                "SELECT s.invoice_number AS Invoice, " +
                        "       DATE_FORMAT(s.sale_timestamp, '%h:%i:%s %p') AS Time, " +
                        "       u.full_name AS Sold_By, " +
                        "       m.brand_name AS Medicine, " +
                        "       m.generic_name AS Generic, " +
                        "       b.batch_number AS Batch, " +
                        "       si.quantity_sold AS Qty, " +
                        "       si.subtotal AS Amount_BDT " +
                        "FROM sales s " +
                        "JOIN users u ON s.served_by = u.user_id " +
                        "JOIN sale_items si ON s.sale_id = si.sale_id " +
                        "JOIN batches b ON si.batch_id = b.batch_id " +
                        "JOIN medicines m ON b.medicine_id = m.medicine_id " +
                        filterCondition +
                        "ORDER BY s.sale_timestamp DESC, s.sale_id DESC, si.sale_item_id ASC";

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement sumStmt = conn.prepareStatement(summarySql)) {
                if (!isAdmin) {
                    sumStmt.setInt(1, currentUserId);
                }
                try (ResultSet srs = sumStmt.executeQuery()) {
                    if (srs.next()) {
                        todayInvoices = srs.getInt("invoice_count");
                        todayTotal = srs.getDouble("today_total");
                    }
                }
            }

            try (PreparedStatement detStmt = conn.prepareStatement(detailSql)) {
                if (!isAdmin) {
                    detStmt.setInt(1, currentUserId);
                }
                try (ResultSet rs = detStmt.executeQuery()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();
                    for (int i = 1; i <= cols; i++) {
                        salesModel.addColumn(meta.getColumnLabel(i));
                    }
                    while (rs.next()) {
                        Object[] row = new Object[cols];
                        for (int i = 1; i <= cols; i++) {
                            row[i - 1] = rs.getObject(i);
                        }
                        salesModel.addRow(row);
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(getOwner(), "Could not load today's sales: " + e.getMessage());
            dispose();
            return;
        }

        GlassUiComponents.LiquidBgPanel bgPanel = new GlassUiComponents.LiquidBgPanel();
        bgPanel.setLayout(new BorderLayout(0, 12));
        bgPanel.setBorder(new EmptyBorder(16, 18, 16, 18));

        GlassUiComponents.GlassPanel topCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(241, 245, 249, 235), false
        );
        topCard.setLayout(new BorderLayout(12, 6));
        topCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel(isAdmin
                ? "SALESMAN MEDICINE SALES TODAY (" + LocalDate.now() + ")"
                : "MY SALES TODAY (" + LocalDate.now() + ")");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(new Color(30, 58, 138));

        JLabel lblSub = new JLabel(isAdmin
                ? "Shows which salesman sold which medicine and how much today"
                : "Personal sales log for " + currentUserName);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(new Color(100, 116, 139));

        titleBlock.add(lblTitle);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(lblSub);

        JLabel lblStats = new JLabel(String.format("%s: BDT %.2f   •   Invoices: %d",
                isAdmin ? "Total Salesman Sale" : "My Today's Sale", todayTotal, todayInvoices));
        lblStats.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblStats.setForeground(new Color(6, 95, 70));

        topCard.add(titleBlock, BorderLayout.WEST);
        topCard.add(lblStats, BorderLayout.EAST);

        GlassUiComponents.GlassPanel tableCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(248, 250, 252, 238), false
        );
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        JTable salesTable = new JTable(salesModel);
        salesTable.setRowHeight(35);
        salesTable.setShowGrid(false);
        salesTable.setIntercellSpacing(new Dimension(0, 0));
        salesTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        salesTable.setBackground(Color.WHITE);
        salesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader sHeader = salesTable.getTableHeader();
        sHeader.setPreferredSize(new Dimension(0, 38));
        sHeader.setReorderingAllowed(false);
        sHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setForeground(new Color(51, 65, 85));
                lbl.setBackground(new Color(241, 245, 249));
                lbl.setHorizontalAlignment(column == 6 ? SwingConstants.CENTER : column == 7 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                        new EmptyBorder(0, 12, 0, 12)
                ));
                return lbl;
            }
        });

        salesTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setFont(new Font("Segoe UI", column == 0 || column == 2 || column == 3 || column == 7 ? Font.BOLD : Font.PLAIN, 13));
                c.setHorizontalAlignment(column == 6 ? SwingConstants.CENTER : column == 7 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                c.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                        new EmptyBorder(0, 12, 0, 12)
                ));

                if (column == 7 && value instanceof Number) {
                    c.setText(String.format("BDT %.2f", ((Number) value).doubleValue()));
                }

                if (isSelected) {
                    c.setBackground(new Color(219, 234, 254));
                    c.setForeground(new Color(30, 58, 138));
                } else {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    c.setForeground(column == 2 ? new Color(30, 58, 138) : new Color(30, 41, 59));
                }
                return c;
            }
        });

        JScrollPane sp = new JScrollPane(salesTable);
        sp.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, BorderLayout.CENTER);

        GlassUiComponents.GlassPanel bottomCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(241, 245, 249, 235), false
        );
        bottomCard.setLayout(new BorderLayout());
        bottomCard.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblFooterHint = new JLabel("Total sold line items today: " + salesModel.getRowCount());
        lblFooterHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblFooterHint.setForeground(new Color(100, 116, 139));

        GlassUiComponents.IosCornerButton btnClose = new GlassUiComponents.IosCornerButton(
                "Close", 7f, new Color(59, 130, 246), new Color(37, 99, 235), Color.WHITE
        );
        btnClose.addActionListener(e -> dispose());

        bottomCard.add(lblFooterHint, BorderLayout.WEST);
        bottomCard.add(btnClose, BorderLayout.EAST);

        bgPanel.add(topCard, BorderLayout.NORTH);
        bgPanel.add(tableCard, BorderLayout.CENTER);
        bgPanel.add(bottomCard, BorderLayout.SOUTH);

        setContentPane(bgPanel);
    }
}