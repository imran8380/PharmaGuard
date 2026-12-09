package pharmaguard;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class InvoicePdfDialog extends JDialog {
    public static class SaleLine {
        public final int batchId;
        public final String batchNo;
        public final int qty;
        public final double unitPrice;
        public final double lineTotal;

        public SaleLine(int batchId, String batchNo, int qty, double unitPrice, double lineTotal) {
            this.batchId = batchId;
            this.batchNo = batchNo;
            this.qty = qty;
            this.unitPrice = unitPrice;
            this.lineTotal = lineTotal;
        }
    }

    public static class InvoiceRecord {
        public final int saleId;
        public final String invoiceNumber;
        public final String dateTime;
        public final String servedBy;
        public final String brandName;
        public final String genericName;
        public final int totalQty;
        public final double totalAmount;
        public final List<SaleLine> lines;

        public InvoiceRecord(int saleId, String invoiceNumber, String dateTime, String servedBy,
                             String brandName, String genericName, int totalQty, double totalAmount,
                             List<SaleLine> lines) {
            this.saleId = saleId;
            this.invoiceNumber = invoiceNumber;
            this.dateTime = dateTime;
            this.servedBy = servedBy;
            this.brandName = brandName;
            this.genericName = genericName;
            this.totalQty = totalQty;
            this.totalAmount = totalAmount;
            this.lines = lines;
        }
    }

    private final InvoiceRecord record;
    private boolean pdfPrinted = false;

    public InvoicePdfDialog(Frame owner, InvoiceRecord record) {
        super(owner, "Sale Invoice (Print PDF to Confirm) - " + record.invoiceNumber, true);
        this.record = record;

        setSize(600, 470);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        buildUi();
    }

    public boolean showAndWaitForPdf() {
        setVisible(true);
        return pdfPrinted;
    }

    private void buildUi() {
        GlassUiComponents.LiquidBgPanel bgPanel = new GlassUiComponents.LiquidBgPanel();
        bgPanel.setLayout(new BorderLayout(0, 12));
        bgPanel.setBorder(new EmptyBorder(16, 18, 16, 18));

        GlassUiComponents.GlassPanel headerCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(241, 245, 249, 235), false
        );
        headerCard.setLayout(new BorderLayout(10, 6));
        headerCard.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);

        JLabel title = new JLabel("PHARMAGUARD INVOICE");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(30, 58, 138));

        JLabel invBadge = new JLabel(record.invoiceNumber);
        invBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        invBadge.setForeground(new Color(37, 99, 235));

        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(invBadge, BorderLayout.EAST);

        JPanel metaGrid = new JPanel(new GridLayout(2, 1, 3, 3));
        metaGrid.setOpaque(false);

        JLabel medMeta = new JLabel("Medicine: " + record.brandName + " (" + record.genericName + ")   •   Total Qty: " + record.totalQty + " pcs");
        medMeta.setFont(new Font("Segoe UI", Font.BOLD, 12));
        medMeta.setForeground(new Color(15, 23, 42));

        JLabel staffMeta = new JLabel("Date: " + record.dateTime + "   •   Served By: " + record.servedBy + "   •   Save PDF to confirm sale");
        staffMeta.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        staffMeta.setForeground(new Color(100, 116, 139));

        metaGrid.add(medMeta);
        metaGrid.add(staffMeta);

        headerCard.add(titleRow, BorderLayout.NORTH);
        headerCard.add(metaGrid, BorderLayout.CENTER);

        GlassUiComponents.GlassPanel tableCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(248, 250, 252, 238), false
        );
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(10, 12, 10, 12));

        String[] itemCols = {"Batch No", "Qty", "Unit Price (BDT)", "Subtotal (BDT)"};
        DefaultTableModel itemModel = new DefaultTableModel(itemCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (SaleLine sl : record.lines) {
            itemModel.addRow(new Object[]{
                    sl.batchNo,
                    sl.qty,
                    String.format("BDT %.2f", sl.unitPrice),
                    String.format("BDT %.2f", sl.lineTotal)
            });
        }

        JTable itemTable = new JTable(itemModel);
        itemTable.setRowHeight(34);
        itemTable.setShowGrid(false);
        itemTable.setIntercellSpacing(new Dimension(0, 0));
        itemTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        itemTable.setBackground(Color.WHITE);
        itemTable.setSelectionBackground(new Color(219, 234, 254));
        itemTable.setSelectionForeground(new Color(30, 58, 138));

        JTableHeader iHeader = itemTable.getTableHeader();
        iHeader.setPreferredSize(new Dimension(0, 34));
        iHeader.setReorderingAllowed(false);
        iHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setForeground(new Color(51, 65, 85));
                lbl.setBackground(new Color(241, 245, 249));
                lbl.setHorizontalAlignment(column == 1 ? SwingConstants.CENTER : column >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 232, 240)),
                        new EmptyBorder(0, 10, 0, 10)
                ));
                return lbl;
            }
        });

        itemTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setFont(new Font("Segoe UI", column == 3 ? Font.BOLD : Font.PLAIN, 12));
                c.setHorizontalAlignment(column == 1 ? SwingConstants.CENTER : column >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                c.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(241, 245, 249)),
                        new EmptyBorder(0, 10, 0, 10)
                ));
                if (isSelected) {
                    c.setBackground(new Color(219, 234, 254));
                    c.setForeground(new Color(30, 58, 138));
                } else {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    c.setForeground(new Color(30, 41, 59));
                }
                return c;
            }
        });

        JScrollPane sp = new JScrollPane(itemTable);
        sp.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240), 1));
        sp.getViewport().setBackground(Color.WHITE);
        tableCard.add(sp, BorderLayout.CENTER);

        GlassUiComponents.GlassPanel bottomCard = new GlassUiComponents.GlassPanel(
                18, new Color(255, 255, 255, 248), new Color(241, 245, 249, 235), false
        );
        bottomCard.setLayout(new BorderLayout(10, 0));
        bottomCard.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblTotalPayable = new JLabel(String.format("Total Amount: BDT %.2f", record.totalAmount));
        lblTotalPayable.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalPayable.setForeground(new Color(6, 95, 70));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        GlassUiComponents.IosCornerButton btnDownloadPdf = new GlassUiComponents.IosCornerButton(
                "Download PDF",
                7f,
                new Color(59, 130, 246),
                new Color(37, 99, 235),
                Color.WHITE
        );
        btnDownloadPdf.addActionListener(e -> {
            if (exportInvoiceToPdf()) {
                pdfPrinted = true;
                dispose();
            }
        });

        GlassUiComponents.IosCornerButton btnClose = new GlassUiComponents.IosCornerButton(
                "Close",
                7f,
                new Color(241, 245, 249),
                new Color(226, 232, 240),
                new Color(30, 41, 59)
        );
        btnClose.addActionListener(e -> {
            pdfPrinted = false;
            dispose();
        });

        btnRow.add(btnDownloadPdf);
        btnRow.add(btnClose);

        bottomCard.add(lblTotalPayable, BorderLayout.WEST);
        bottomCard.add(btnRow, BorderLayout.EAST);

        bgPanel.add(headerCard, BorderLayout.NORTH);
        bgPanel.add(tableCard, BorderLayout.CENTER);
        bgPanel.add(bottomCard, BorderLayout.SOUTH);

        setContentPane(bgPanel);
    }

    private boolean exportInvoiceToPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save Invoice PDF");
        chooser.setSelectedFile(new File(record.invoiceNumber + ".pdf"));

        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return false;

        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".pdf")) {
            target = new File(target.getParentFile(), target.getName() + ".pdf");
        }

        List<String> pdfLines = new ArrayList<>();
        pdfLines.add("PHARMAGUARD - FEFO PHARMACY SALE INVOICE");
        pdfLines.add("----------------------------------------------------------------------");
        pdfLines.add("Invoice Number : " + record.invoiceNumber);
        pdfLines.add("Date & Time    : " + record.dateTime);
        pdfLines.add("Served By      : " + record.servedBy);
        pdfLines.add("Medicine       : " + record.brandName + " (" + record.genericName + ")");
        pdfLines.add("Total Quantity : " + record.totalQty + " pcs");
        pdfLines.add("----------------------------------------------------------------------");
        pdfLines.add("Batch No         Qty        Unit Price (BDT)    Subtotal (BDT)");
        pdfLines.add("----------------------------------------------------------------------");
        for (SaleLine sl : record.lines) {
            pdfLines.add(String.format("%-16s %-10d %-19.2f %.2f",
                    sl.batchNo, sl.qty, sl.unitPrice, sl.lineTotal));
        }
        pdfLines.add("----------------------------------------------------------------------");
        pdfLines.add(String.format("TOTAL PAYABLE AMOUNT: BDT %.2f", record.totalAmount));
        pdfLines.add("Thank you for choosing PharmaGuard.");

        try {
            byte[] pdfBytes = buildSimplePdfBytes(pdfLines);
            try (FileOutputStream fos = new FileOutputStream(target)) {
                fos.write(pdfBytes);
            }
            openFileImmediately(target);
            return true;
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to export PDF: " + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }
    }

    private void openFileImmediately(File pdfFile) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(pdfFile);
                return;
            }
        } catch (IOException ignored) {
        }
        JOptionPane.showMessageDialog(
                this,
                "PDF exported to:\n" + pdfFile.getAbsolutePath() + "\n(Could not auto-open viewer automatically.)",
                "PDF Exported",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private static byte[] buildSimplePdfBytes(List<String> lines) throws IOException {
        StringBuilder streamBuilder = new StringBuilder();
        streamBuilder.append("BT\n/F1 11 Tf\n50 750 Td\n16 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String escaped = escapePdfText(lines.get(i));
            if (i == 0) {
                streamBuilder.append("(").append(escaped).append(") Tj\n");
            } else {
                streamBuilder.append("T* (").append(escaped).append(") Tj\n");
            }
        }
        streamBuilder.append("ET\n");
        byte[] contentBytes = streamBuilder.toString().getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");

        int[] offsets = new int[6];

        offsets[1] = out.size();
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets[2] = out.size();
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets[3] = out.size();
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] " +
                "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets[4] = out.size();
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        offsets[5] = out.size();
        writeAscii(out, "5 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        out.write(contentBytes);
        writeAscii(out, "endstream\nendobj\n");

        int xrefPos = out.size();
        writeAscii(out, "xref\n0 6\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i <= 5; i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets[i]));
        }

        writeAscii(out, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private static String escapePdfText(String input) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c >= 32 && c <= 126) {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}