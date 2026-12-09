package pharmaguard;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

public final class GlassUiComponents {
    private GlassUiComponents() {
    }

    public static class LiquidBgPanel extends JPanel {
        public LiquidBgPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean dark = ThemeManager.isDarkMode();

            if (!dark) {
                g2.setPaint(new GradientPaint(0, 0, new Color(224, 230, 238), w, h, new Color(206, 214, 226)));
                g2.fillRect(0, 0, w, h);

                g2.setPaint(new RadialGradientPaint(
                        new Point((int) (w * 0.18), (int) (h * 0.18)),
                        Math.max(w, h) * 0.55f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(148, 163, 184, 52), new Color(148, 163, 184, 0)}
                ));
                g2.fillRect(0, 0, w, h);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(26, 28, 32), w, h, new Color(14, 16, 19)));
                g2.fillRect(0, 0, w, h);

                g2.setPaint(new RadialGradientPaint(
                        new Point((int) (w * 0.25), (int) (h * 0.2)),
                        Math.max(w, h) * 0.55f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(255, 255, 255, 22), new Color(255, 255, 255, 0)}
                ));
                g2.fillRect(0, 0, w, h);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class GlassPanel extends JPanel {
        private final int arc;
        private final Color topColor;
        private final Color bottomColor;
        private final boolean hoverable;
        private boolean hovered = false;
        private float hoverAnim = 0f;

        public GlassPanel(int arc, Color topColor, Color bottomColor, boolean hoverable) {
            this.arc = arc;
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            this.hoverable = hoverable;
            setOpaque(false);

            if (hoverable) {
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

                Timer animTimer = new Timer(16, e -> {
                    float target = hovered ? 1f : 0f;
                    if (Math.abs(hoverAnim - target) > 0.015f) {
                        hoverAnim += (target - hoverAnim) * 0.25f;
                        repaint();
                    } else if (hoverAnim != target) {
                        hoverAnim = target;
                        repaint();
                    }
                });
                animTimer.start();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean dark = ThemeManager.isDarkMode();

            float scale = hoverable ? (1.0f + (hoverAnim * 0.022f)) : 1.0f;
            float cx = w / 2f;
            float cy = h / 2f;
            AffineTransform oldTx = g2.getTransform();
            if (scale != 1.0f) {
                g2.translate(cx, cy);
                g2.scale(scale, scale);
                g2.translate(-cx, -cy);
            }

            float inset = hoverable ? 2.5f : 0.5f;
            float drawW = Math.max(4f, w - inset * 2f);
            float drawH = Math.max(4f, h - inset * 2f);
            RoundRectangle2D shape = new RoundRectangle2D.Float(inset, inset, drawW, drawH, arc, arc);

            int shadowAlpha = dark ? (50 + Math.round(hoverAnim * 25)) : (22 + Math.round(hoverAnim * 18));
            g2.setColor(dark ? new Color(0, 0, 0, shadowAlpha) : new Color(30, 41, 59, shadowAlpha));
            g2.fill(new RoundRectangle2D.Float(inset + 1f, inset + 2f, drawW, drawH, arc, arc));

            Color c1 = !dark
                    ? blend(new Color(233, 238, 245, 235), new Color(242, 246, 250, 245), hoverAnim)
                    : blend(new Color(34, 37, 42, 160), new Color(48, 52, 59, 185), hoverAnim);
            Color c2 = !dark
                    ? blend(new Color(216, 224, 235, 225), new Color(228, 234, 243, 240), hoverAnim)
                    : blend(new Color(20, 22, 25, 170), new Color(30, 33, 38, 195), hoverAnim);

            g2.setPaint(new GradientPaint(0, inset, c1, 0, inset + drawH, c2));
            g2.fill(shape);

            int topBorderAlpha = !dark ? (165 + Math.round(hoverAnim * 65)) : (75 + Math.round(hoverAnim * 50));
            int botBorderAlpha = !dark ? (105 + Math.round(hoverAnim * 45)) : (32 + Math.round(hoverAnim * 28));
            g2.setPaint(new GradientPaint(
                    0, inset, new Color(255, 255, 255, topBorderAlpha),
                    0, inset + drawH, new Color(100, 116, 139, botBorderAlpha)
            ));
            g2.setStroke(new BasicStroke(1f + hoverAnim * 0.35f));
            g2.draw(shape);

            g2.setTransform(oldTx);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class LiquidGlassNavButton extends JButton {
        private static final int FRAME_ARC = 14;
        private boolean active;
        private boolean hovered = false;
        private float hoverAnim = 0f;

        public LiquidGlassNavButton(String text, boolean active) {
            super(text);
            this.active = active;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(180, 40));
            setBorder(new EmptyBorder(0, 12, 0, 12));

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

            Timer timer = new Timer(18, e -> {
                float target = hovered ? 1f : 0f;
                if (Math.abs(hoverAnim - target) > 0.02f) {
                    hoverAnim += (target - hoverAnim) * 0.24f;
                    repaint();
                } else if (hoverAnim != target) {
                    hoverAnim = target;
                    repaint();
                }
            });
            timer.start();
        }

        public void setActiveState(boolean active) {
            this.active = active;
            setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean dark = ThemeManager.isDarkMode();

            RoundRectangle2D frame = new RoundRectangle2D.Float(2, 2, w - 4, h - 4, FRAME_ARC, FRAME_ARC);

            if (!dark) {
                if (active) {
                    g2.setColor(new Color(30, 41, 59, 28));
                    g2.fill(new RoundRectangle2D.Float(3, 4, w - 6, h - 5, FRAME_ARC, FRAME_ARC));

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(198, 220, 248, 235),
                            0, h - 2, new Color(142, 182, 234, 215)
                    ));
                    g2.fill(frame);

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(255, 255, 255, 225),
                            0, h - 2, new Color(71, 85, 105, 135)
                    ));
                    g2.setStroke(new BasicStroke(1.1f));
                    g2.draw(frame);
                }

                if (hoverAnim > 0.01f) {
                    int hTop = (int) (hoverAnim * 210);
                    int hBot = (int) (hoverAnim * 170);
                    int hBorder = (int) (hoverAnim * 200);

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(180, 209, 245, hTop),
                            0, h - 2, new Color(116, 164, 226, hBot)
                    ));
                    g2.fill(frame);

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(255, 255, 255, hBorder),
                            0, h - 2, new Color(71, 85, 105, (int) (hBorder * 0.7f))
                    ));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(frame);
                }

                setForeground(active ? new Color(15, 23, 42) : (hovered ? new Color(30, 58, 138) : new Color(30, 41, 59)));
            } else {
                if (active) {
                    g2.setColor(new Color(0, 0, 0, 55));
                    g2.fill(new RoundRectangle2D.Float(3, 4, w - 6, h - 5, FRAME_ARC, FRAME_ARC));

                    g2.setPaint(new GradientPaint(
                            0, 0, new Color(255, 255, 255, 105),
                            0, h, new Color(255, 255, 255, 50)
                    ));
                    g2.fill(frame);

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(255, 255, 255, 140),
                            0, h - 2, new Color(255, 255, 255, 63)
                    ));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(frame);
                }

                if (hoverAnim > 0.01f) {
                    int hTop = (int) (hoverAnim * 78);
                    int hBot = (int) (hoverAnim * 36);
                    int hBorder = (int) (hoverAnim * 115);

                    g2.setPaint(new GradientPaint(
                            0, 0, new Color(255, 255, 255, hTop),
                            0, h, new Color(255, 255, 255, hBot)
                    ));
                    g2.fill(frame);

                    g2.setPaint(new GradientPaint(
                            0, 2, new Color(255, 255, 255, hBorder),
                            0, h - 2, new Color(255, 255, 255, (int) (hBorder * 0.45f))
                    ));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(frame);
                }

                setForeground(active ? Color.WHITE : (hovered ? new Color(243, 244, 246) : new Color(209, 213, 219)));
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class LiquidGlassPillButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private final Color textColor;
        private boolean hovered = false;
        private boolean pressed = false;

        public LiquidGlassPillButton(String text, Color baseColor, Color hoverColor, Color textColor) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.textColor = textColor;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(textColor);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(7, 16, 7, 16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            boolean dark = ThemeManager.isDarkMode();

            g2.setColor(dark ? new Color(0, 0, 0, 50) : new Color(30, 41, 59, 20));
            g2.fillRoundRect(2, 3, w - 3, h - 3, h - 3, h - 3);

            RoundRectangle2D pill = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h - 2, h - 2);
            Color fill = pressed ? darken(hoverColor, 12) : (hovered ? hoverColor : baseColor);
            g2.setColor(fill);
            g2.fill(pill);

            if (!dark) {
                g2.setColor(new Color(100, 116, 139, 130));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            } else {
                g2.setColor(new Color(255, 255, 255, hovered ? 95 : 55));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            }

            g2.dispose();
            setForeground(textColor);
            super.paintComponent(g);
        }
    }

    public static class IosCornerButton extends JButton {
        private final float radius;
        private final Color baseColor;
        private final Color hoverColor;
        private final Color textColor;
        private boolean hovered = false;

        public IosCornerButton(String text, float radius, Color baseColor, Color hoverColor, Color textColor) {
            super(text);
            this.radius = radius;
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.textColor = textColor;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(textColor);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(7, 16, 7, 16));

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

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = Math.round(radius * 2);
            RoundRectangle2D box = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, arc, arc);

            g2.setColor(hovered ? hoverColor : baseColor);
            g2.fill(box);

            if (!ThemeManager.isDarkMode()) {
                g2.setColor(new Color(100, 116, 139, 120));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(box);
            } else {
                g2.setColor(new Color(255, 255, 255, 65));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(box);
            }

            g2.dispose();
            setForeground(textColor);
            super.paintComponent(g);
        }
    }

    public static class IosCircleSearchBar extends JPanel {
        private final JTextField textField;

        public IosCircleSearchBar() {
            setLayout(new BorderLayout(8, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 14, 0, 14));

            JLabel icon = new JLabel("🔍");
            icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
            icon.setForeground(ThemeManager.isDarkMode() ? ThemeManager.textSecondary() : new Color(51, 65, 85));

            textField = new JTextField();
            textField.setOpaque(false);
            textField.setBorder(null);
            textField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            textField.setForeground(ThemeManager.textPrimary());
            textField.setCaretColor(ThemeManager.textPrimary());

            add(icon, BorderLayout.WEST);
            add(textField, BorderLayout.CENTER);
        }

        public JTextField getTextField() {
            return textField;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);

            if (!ThemeManager.isDarkMode()) {
                g2.setColor(new Color(30, 41, 59, 18));
                g2.fill(new RoundRectangle2D.Float(1.5f, 2.5f, w - 2f, h - 2f, h, h));
                g2.setColor(new Color(232, 237, 244, 240));
                g2.fill(pill);
                g2.setColor(new Color(100, 116, 139, 125));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            } else {
                g2.setColor(new Color(26, 29, 34, 185));
                g2.fill(pill);
                g2.setColor(new Color(255, 255, 255, 65));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class IosCircleTextField extends JPanel {
        private final JTextField textField;

        public IosCircleTextField(int columns, int alignment) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(0, 12, 0, 12));

            textField = new JTextField(columns);
            textField.setHorizontalAlignment(alignment);
            textField.setOpaque(false);
            textField.setBorder(null);
            textField.setFont(new Font("Segoe UI", Font.BOLD, 13));
            textField.setForeground(ThemeManager.textPrimary());
            textField.setCaretColor(ThemeManager.textPrimary());
            add(textField, BorderLayout.CENTER);
        }

        public JTextField getTextField() {
            return textField;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);

            if (!ThemeManager.isDarkMode()) {
                g2.setColor(new Color(232, 237, 244, 240));
                g2.fill(pill);
                g2.setColor(new Color(100, 116, 139, 125));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            } else {
                g2.setColor(new Color(26, 29, 34, 185));
                g2.fill(pill);
                g2.setColor(new Color(255, 255, 255, 65));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class IosCircleComboBox<E> extends JPanel {
        private final JComboBox<E> comboBox;

        public IosCircleComboBox() {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(2, 10, 2, 10));

            comboBox = new JComboBox<>();
            comboBox.setOpaque(false);
            comboBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            comboBox.setForeground(ThemeManager.textPrimary());
            comboBox.setBackground(ThemeManager.isDarkMode() ? ThemeManager.surfaceSubtle() : new Color(232, 237, 244));
            comboBox.setUI(new BasicComboBoxUI() {
                @Override
                protected JButton createArrowButton() {
                    JButton btn = super.createArrowButton();
                    btn.setOpaque(false);
                    btn.setContentAreaFilled(false);
                    btn.setBorder(null);
                    return btn;
                }
            });
            add(comboBox, BorderLayout.CENTER);
        }

        public JComboBox<E> getComboBox() {
            return comboBox;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);

            if (!ThemeManager.isDarkMode()) {
                g2.setColor(new Color(232, 237, 244, 240));
                g2.fill(pill);
                g2.setColor(new Color(100, 116, 139, 125));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            } else {
                g2.setColor(new Color(26, 29, 34, 185));
                g2.fill(pill);
                g2.setColor(new Color(255, 255, 255, 65));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(pill);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class ZoomBannerPanel extends JPanel {
        public ZoomBannerPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D banner = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 24, 24);

            g2.setColor(ThemeManager.isDarkMode() ? new Color(0, 0, 0, 55) : new Color(30, 41, 59, 22));
            g2.fill(new RoundRectangle2D.Float(1.5f, 2.5f, w - 2f, h - 2f, 24, 24));

            if (!ThemeManager.isDarkMode()) {
                g2.setPaint(new GradientPaint(0, 0, new Color(59, 130, 246), w, h, new Color(37, 99, 235)));
                g2.fill(banner);

                g2.setColor(new Color(255, 255, 255, 32));
                g2.fillOval(w - 170, -45, 220, 220);
                g2.fillOval(w - 90, 40, 140, 140);

                g2.setColor(new Color(255, 255, 255, 180));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(banner);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(42, 46, 52, 210), w, h, new Color(22, 24, 28, 210)));
                g2.fill(banner);

                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(w - 170, -45, 220, 220);
                g2.fillOval(w - 90, 40, 140, 140);

                g2.setColor(new Color(255, 255, 255, 75));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(banner);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class VectorLogoBadge extends JPanel {
        private final Color color;
        private final String type;

        public VectorLogoBadge(Color color, String type) {
            this.color = color;
            this.type = type;
            setOpaque(false);
            setPreferredSize(new Dimension(28, 28));
            setMaximumSize(new Dimension(28, 28));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int s = Math.min(getWidth(), getHeight());
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), ThemeManager.isDarkMode() ? 45 : 32));
            g2.fillOval(1, 1, s - 2, s - 2);

            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            int cx = s / 2;
            int cy = s / 2;

            switch (type) {
                case "SHIELD":
                    g2.drawRoundRect(cx - 5, cy - 6, 10, 12, 4, 4);
                    g2.drawLine(cx - 2, cy, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 3, cy - 2);
                    break;
                case "CLOCK":
                    g2.drawOval(cx - 6, cy - 6, 12, 12);
                    g2.drawLine(cx, cy, cx, cy - 3);
                    g2.drawLine(cx, cy, cx + 3, cy);
                    break;
                case "ALERT":
                    g2.drawLine(cx, cy - 6, cx, cy + 1);
                    g2.fillOval(cx - 1, cy + 4, 3, 3);
                    break;
                case "LOW":
                    g2.drawLine(cx - 5, cy + 4, cx - 2, cy - 1);
                    g2.drawLine(cx - 2, cy - 1, cx + 1, cy + 2);
                    g2.drawLine(cx + 1, cy + 2, cx + 5, cy - 4);
                    break;
                default:
                    g2.drawRoundRect(cx - 6, cy - 5, 12, 10, 3, 3);
                    g2.drawLine(cx - 6, cy - 1, cx + 6, cy - 1);
                    break;
            }

            g2.dispose();
        }
    }

    private static Color blend(Color a, Color b, float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
        int al = Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * clamped);
        return new Color(r, g, bl, al);
    }

    private static Color darken(Color c, int amount) {
        return new Color(
                Math.max(0, c.getRed() - amount),
                Math.max(0, c.getGreen() - amount),
                Math.max(0, c.getBlue() - amount),
                c.getAlpha()
        );
    }
}