package miniRPG.ui.screen;

import miniRPG.character.Player;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/** Compact player status card shared by the world, shop, and dungeon screens. */
public class HudPanel extends JPanel implements PropertyChangeListener {

    private final JLabel identityLabel = new JLabel("ADVENTURER");
    private final JLabel levelLabel = new JLabel("LEVEL 1");
    private final JLabel goldLabel = new JLabel("GOLD 0");
    private final JLabel expLabel = new JLabel("EXP 0 / 1000");
    private final JProgressBar expBar = new JProgressBar(0, 1000);

    private AppFrame boundFrame;

    public HudPanel() {
        setOpaque(false);
        setBorder(new EmptyBorder(10, 13, 10, 13));
        setLayout(new GridBagLayout());

        UiKit.setFont(identityLabel, 13f, true);
        identityLabel.setForeground(UiKit.ACCENT);
        UiKit.setFont(levelLabel, 12f, true);
        levelLabel.setForeground(UiKit.TEXT);
        UiKit.setFont(goldLabel, 12f, true);
        goldLabel.setForeground(UiKit.ACCENT_BRIGHT);
        UiKit.setFont(expLabel, 11f, false);
        expLabel.setForeground(UiKit.MUTED);

        expBar.setBorderPainted(false);
        expBar.setStringPainted(false);
        expBar.setForeground(UiKit.CYAN);
        expBar.setBackground(new Color(7, 14, 25));
        expBar.setPreferredSize(new Dimension(232, 7));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;

        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, 4, 0);
        add(identityLabel, constraints);

        JPanel details = UiKit.transparent(new BorderLayout());
        details.add(levelLabel, BorderLayout.WEST);
        details.add(goldLabel, BorderLayout.EAST);
        constraints.gridy = 1;
        constraints.insets = new Insets(0, 0, 5, 0);
        add(details, constraints);

        constraints.gridy = 2;
        constraints.insets = new Insets(0, 0, 3, 0);
        add(expLabel, constraints);

        constraints.gridy = 3;
        constraints.insets = new Insets(0, 0, 0, 0);
        add(expBar, constraints);
    }

    public void bind(AppFrame frame) {
        if (boundFrame != null) boundFrame.removeAppListener(this);
        boundFrame = frame;
        if (boundFrame != null) {
            boundFrame.addAppListener(this);
            syncFromFrame(boundFrame);
        }
    }

    public void syncFromFrame(AppFrame frame) {
        if (frame == null) return;

        int coin = frame.getCurrentCoin();
        int exp = frame.getCurrentExp();
        int level = (exp / 1000) + 1;
        int expInto = exp % 1000;

        Player player = frame.getCurrentPlayer();
        if (player != null) {
            level = player.getLevel();
            expInto = player.getExpIntoLevel();
        }

        String username = frame.getCurrentUsername();
        identityLabel.setText(username == null || username.trim().isEmpty()
                ? "ADVENTURER"
                : username.toUpperCase());
        levelLabel.setText("LEVEL " + level);
        goldLabel.setText("GOLD " + coin);
        expLabel.setText("EXP " + expInto + " / 1000");
        expBar.setValue(Math.max(0, Math.min(1000, expInto)));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(7, 14, 25, 225));
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g2.setColor(new Color(166, 191, 218, 105));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
        g2.dispose();
        super.paintComponent(graphics);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (boundFrame == null) return;

        String property = event.getPropertyName();
        if ("coin".equals(property) || "exp".equals(property) || "stats".equals(property)) {
            SwingUtilities.invokeLater(() -> syncFromFrame(boundFrame));
        }
    }
}
