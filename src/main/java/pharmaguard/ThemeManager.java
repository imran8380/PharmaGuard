package pharmaguard;

import javax.swing.*;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public final class ThemeManager {
    private static boolean darkMode = false;
    private static final List<Runnable> listeners = new ArrayList<>();

    private ThemeManager() {
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void setDarkMode(boolean enabled) {
        if (darkMode == enabled) return;
        darkMode = enabled;
        for (Runnable r : new ArrayList<>(listeners)) {
            r.run();
        }
    }

    public static void addListener(Runnable listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    // Light Mode untouched; Dark Mode uses rich dark palette matching the glass/pill style
    public static Color bgPrimary() {
        return darkMode ? new Color(10, 15, 28) : new Color(241, 245, 249);
    }

    public static Color surfaceCard() {
        return darkMode ? new Color(18, 26, 44) : new Color(255, 255, 255);
    }

    public static Color surfaceSubtle() {
        return darkMode ? new Color(26, 37, 60) : new Color(248, 250, 252);
    }

    public static Color searchDarkBg() {
        return darkMode ? new Color(15, 23, 42, 245) : new Color(255, 255, 255, 225);
    }

    public static Color cardTop() {
        return darkMode ? new Color(20, 30, 52, 238) : new Color(255, 255, 255, 246);
    }

    public static Color cardBottom() {
        return darkMode ? new Color(13, 20, 36, 242) : new Color(248, 250, 252, 236);
    }

    public static Color pillBg() {
        return darkMode ? new Color(25, 36, 58, 235) : new Color(241, 245, 249, 220);
    }

    public static Color pillActiveBg() {
        return darkMode ? new Color(37, 99, 235, 165) : new Color(219, 234, 254, 245);
    }

    public static Color textPrimary() {
        return darkMode ? new Color(248, 250, 252) : new Color(15, 23, 42);
    }

    public static Color textSecondary() {
        return darkMode ? new Color(148, 163, 184) : new Color(100, 116, 139);
    }

    public static Color borderCrisp() {
        return darkMode ? new Color(38, 52, 79) : new Color(203, 213, 225);
    }

    public static Color borderSoft() {
        return darkMode ? new Color(30, 42, 66) : new Color(226, 232, 240);
    }

    public static Color accentPrimary() {
        return darkMode ? new Color(59, 130, 246) : new Color(37, 99, 235);
    }

    public static Color accentHover() {
        return darkMode ? new Color(37, 99, 235) : new Color(29, 78, 216);
    }

    public static Color tableBg() {
        return darkMode ? new Color(16, 24, 40, 245) : new Color(255, 255, 255, 238);
    }

    public static Color tableAltRow() {
        return darkMode ? new Color(22, 32, 53, 245) : new Color(248, 250, 252, 238);
    }

    public static Color tableHeaderBg() {
        return darkMode ? new Color(24, 35, 58, 250) : new Color(241, 245, 249, 245);
    }

    public static Color shadowColor() {
        return darkMode ? new Color(2, 6, 23, 120) : new Color(15, 23, 42, 28);
    }

    public static void applyTheme(Container root) {
        if (root == null) return;
        styleComponent(root);
        for (Component child : root.getComponents()) {
            if (child instanceof Container) {
                applyTheme((Container) child);
            } else {
                styleComponent(child);
            }
        }
        root.revalidate();
        root.repaint();
    }

    private static void styleComponent(Component c) {
        if (c instanceof JTable table) {
            table.setBackground(tableBg());
            table.setForeground(textPrimary());
            table.setSelectionBackground(darkMode ? new Color(37, 99, 235, 190) : new Color(219, 234, 254));
            table.setSelectionForeground(darkMode ? Color.WHITE : new Color(30, 58, 138));
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setBackground(tableHeaderBg());
                header.setForeground(textPrimary());
            }
        } else if (c instanceof JTextField tf) {
            tf.setForeground(textPrimary());
            tf.setCaretColor(textPrimary());
            tf.setBackground(darkMode ? ThemeManager.searchDarkBg() : Color.WHITE);
        } else if (c instanceof JPasswordField pf) {
            pf.setForeground(textPrimary());
            pf.setCaretColor(textPrimary());
            pf.setBackground(darkMode ? ThemeManager.searchDarkBg() : Color.WHITE);
        } else if (c instanceof JComboBox<?> combo) {
            combo.setForeground(textPrimary());
            combo.setBackground(darkMode ? ThemeManager.surfaceSubtle() : Color.WHITE);
        }
    }
}