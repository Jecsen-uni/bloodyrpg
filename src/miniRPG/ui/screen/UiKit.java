package miniRPG.ui.screen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/** Shared visual language for the BloodyRPG Swing interface. */
public final class UiKit {

    public static final Color BACKGROUND = new Color(9, 15, 27);
    public static final Color SURFACE = new Color(17, 28, 45);
    public static final Color SURFACE_RAISED = new Color(25, 39, 60);
    public static final Color BORDER = new Color(146, 172, 201, 90);
    public static final Color TEXT = new Color(245, 248, 252);
    public static final Color MUTED = new Color(171, 188, 207);
    public static final Color ACCENT = new Color(247, 190, 76);
    public static final Color ACCENT_BRIGHT = new Color(255, 214, 112);
    public static final Color CYAN = new Color(98, 219, 225);
    public static final Color SUCCESS = new Color(83, 214, 133);
    public static final Color DANGER = new Color(245, 112, 112);

    public static final Dimension HUD_SIZE = new Dimension(260, 98);
    public static final Dimension BACK_SIZE = new Dimension(132, 42);
    public static final Dimension EXIT_SIZE = new Dimension(88, 36);
    public static final Dimension BTN_GHOST_SIZE = new Dimension(132, 42);

    private UiKit() {}

    public static void setFixedSize(JComponent component, Dimension size) {
        component.setPreferredSize(size);
        component.setMinimumSize(size);
        component.setMaximumSize(size);
    }

    public static void setFont(JComponent component, float size, boolean bold) {
        component.setFont(component.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
    }

    public static void styleKicker(JLabel label) {
        label.setForeground(ACCENT);
        setFont(label, 11f, true);
    }

    public static void styleTitle(JLabel label) {
        label.setForeground(TEXT);
        setFont(label, 28f, true);
    }

    public static void styleSectionTitle(JLabel label) {
        label.setForeground(TEXT);
        setFont(label, 20f, true);
    }

    public static void styleBody(JLabel label) {
        label.setForeground(MUTED);
        setFont(label, 13f, false);
    }

    public static void styleFieldLabel(JLabel label) {
        label.setForeground(MUTED);
        setFont(label, 12f, true);
    }

    public static void styleInput(JTextField field) {
        field.setForeground(TEXT);
        field.setBackground(new Color(7, 14, 25));
        field.setCaretColor(ACCENT_BRIGHT);
        field.setFont(field.getFont().deriveFont(Font.PLAIN, 14f));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(134, 164, 194, 130), 1),
                new EmptyBorder(10, 12, 10, 12)
        ));
        field.setOpaque(true);
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel card(LayoutManager layout, int radius) {
        return new RoundedPanel(layout, SURFACE, BORDER, radius);
    }

    public static JPanel raisedCard(LayoutManager layout, int radius) {
        return new RoundedPanel(layout, SURFACE_RAISED, BORDER, radius);
    }

    public static void applyPrimary(AbstractButton button) {
        applyButton(button, ACCENT, new Color(24, 31, 43), ACCENT_BRIGHT, 14f);
        button.addPropertyChangeListener("enabled",
                event -> button.setBackground(button.isEnabled() ? ACCENT : SURFACE_RAISED));
    }

    public static void applySecondary(AbstractButton button) {
        applyButton(button, SURFACE_RAISED, TEXT, new Color(156, 181, 209, 125), 13f);
    }

    public static void applyGhost(AbstractButton button) {
        applyButton(button, new Color(13, 22, 36), TEXT, new Color(156, 181, 209, 115), 13f);
    }

    public static void applyDanger(AbstractButton button) {
        applyButton(button, new Color(106, 37, 49), TEXT, new Color(255, 154, 154, 170), 13f);
    }

    public static void applyClassButton(AbstractButton button) {
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setForeground(TEXT);
        button.setBackground(new Color(10, 19, 33));
        button.setOpaque(true);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 17f));
        applyFocusBorder(button, new Color(156, 181, 209, 90), new EmptyBorder(10, 10, 10, 10));
        button.setContentAreaFilled(true);
    }

    private static void applyButton(AbstractButton button, Color background, Color foreground,
                                    Color borderColor, float fontSize) {
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setOpaque(true);
        button.setFont(button.getFont().deriveFont(Font.BOLD, fontSize));
        applyFocusBorder(button, borderColor, new EmptyBorder(9, 17, 9, 17));
        button.setContentAreaFilled(true);
    }

    private static void applyFocusBorder(AbstractButton button, Color color, EmptyBorder padding) {
        var normal = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(color, 2, true), padding);
        var focused = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(CYAN, 2, true), padding);
        button.setBorder(normal);
        button.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                button.setBorder(focused);
            }

            @Override
            public void focusLost(FocusEvent event) {
                button.setBorder(normal);
            }
        });
    }

    public static JButton createExitButton(Runnable onClick) {
        JButton button = new JButton("Exit");
        applyDanger(button);
        setFixedSize(button, EXIT_SIZE);
        button.addActionListener(e -> onClick.run());
        return button;
    }

    public static JButton createGoBackButton(Runnable onClick) {
        JButton button = new JButton("Back to Map");
        applySecondary(button);
        setFixedSize(button, BACK_SIZE);
        button.addActionListener(e -> onClick.run());
        return button;
    }

    public static HudPanel buildHud(AppFrame frame) {
        HudPanel hud = new HudPanel();
        hud.bind(frame);
        setFixedSize(hud, HUD_SIZE);
        return hud;
    }

    public static JPanel topBarLeftHud(JComponent hud) {
        JPanel north = transparent(new BorderLayout());
        north.setBorder(new EmptyBorder(16, 16, 0, 16));
        north.add(hud, BorderLayout.WEST);
        return north;
    }

    public static JPanel bottomRightWrap(JComponent component) {
        JPanel panel = transparent(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.SOUTHEAST;
        panel.add(component, constraints);
        return panel;
    }

    public static JLabel pill(String text, Color foreground) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setForeground(foreground);
        setFont(label, 11f, true);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(151, 181, 211, 95), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        label.setOpaque(true);
        label.setBackground(new Color(10, 19, 33, 205));
        return label;
    }

    public static Image loadImage(Class<?> anchor, String path) {
        try (InputStream input = anchor.getResourceAsStream(path)) {
            return input == null ? null : javax.imageio.ImageIO.read(input);
        } catch (IOException ignored) {
            return null;
        }
    }

    public static void drawBackdrop(Graphics graphics, Image image, int width, int height, int overlayAlpha) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setColor(BACKGROUND);
        g2.fillRect(0, 0, width, height);

        if (image != null && width > 0 && height > 0) {
            g2.drawImage(image, 0, 0, width, height, null);
        }

        g2.setColor(new Color(5, 11, 20, Math.max(0, Math.min(220, overlayAlpha))));
        g2.fillRect(0, 0, width, height);

        GradientPaint topFade = new GradientPaint(
                0, 0, new Color(5, 11, 20, 150),
                0, Math.max(1, height / 2), new Color(5, 11, 20, 0)
        );
        g2.setPaint(topFade);
        g2.fillRect(0, 0, width, height / 2);

        GradientPaint bottomFade = new GradientPaint(
                0, Math.max(0, height - 150), new Color(5, 11, 20, 0),
                0, height, new Color(5, 11, 20, 170)
        );
        g2.setPaint(bottomFade);
        g2.fillRect(0, Math.max(0, height - 150), width, 150);
        g2.dispose();
    }

    public static void drawGlass(Graphics2D g2, int x, int y, int width, int height, int radius) {
        g2.setColor(new Color(8, 16, 29, 190));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setColor(new Color(166, 191, 218, 90));
        g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
    }

    public static void drawShadow(Graphics2D g2, int x, int y, int width, int height, int radius) {
        g2.setColor(new Color(0, 0, 0, 95));
        g2.fillRoundRect(x + 4, y + 6, width, height, radius, radius);
    }

    private static final class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color outline;
        private final int radius;

        private RoundedPanel(LayoutManager layout, Color fill, Color outline, int radius) {
            super(layout);
            this.fill = fill;
            this.outline = outline;
            this.radius = radius;
            setOpaque(false);
            setBorder(new EmptyBorder(18, 18, 18, 18));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, 75));
            g2.fillRoundRect(4, 5, getWidth() - 4, getHeight() - 4, radius, radius);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 5, radius, radius);
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, getWidth() - 6, getHeight() - 6, radius, radius);
            g2.dispose();
            super.paintComponent(graphics);
        }
    }
}
