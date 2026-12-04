package miniRPG.ui.screen;

import miniRPG.character.Archer;
import miniRPG.character.Mage;
import miniRPG.character.Player;
import miniRPG.character.Warrior;
import miniRPG.data.PlayerClass;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class AppFrame extends JFrame {

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel root = new JPanel(cardLayout);

    private PlayerClass selectedClass;
    private Player currentPlayer;
    private String currentUsername = "Wanderer";

    private final MapPanel mapPanel;
    private final ShopPanel shopPanel;
    private final DungeonPanel dungeonPanel;
    private final UpgradePanel upgradePanel;

    private final FadeOverlay fadeOverlay = new FadeOverlay();
    private boolean isTransitioning = false;

    private int currentCoin = 0;
    private int currentExp = 0;

    private JButton exitButton;

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    public AppFrame() {
        setTitle("BloodyRPG — Shadowfall");
        setSize(960, 640);
        setMinimumSize(new Dimension(960, 640));
        setMaximumSize(new Dimension(960, 640));
        setResizable(false);
        setBackground(UiKit.BACKGROUND);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                requestExit();
            }
        });
        setLocationRelativeTo(null);
        setUndecorated(true);

        root.add(new CreateCharacterPanel(this), ScreenNames.CREATE);

        mapPanel = new MapPanel(this);
        addWindowFocusListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowLostFocus(java.awt.event.WindowEvent event) {
                mapPanel.clearMovement();
            }
        });
        shopPanel = new ShopPanel(this);
        dungeonPanel = new DungeonPanel(this);
        upgradePanel = new UpgradePanel(this);

        root.add(mapPanel, ScreenNames.MAP);
        root.add(shopPanel, ScreenNames.SHOP);
        root.add(dungeonPanel, ScreenNames.DUNGEON);
        root.add(upgradePanel, ScreenNames.UPGRADE);

        add(root);
        initExitButton();
        root.setBackground(UiKit.BACKGROUND);
        setGlassPane(fadeOverlay);
        fadeOverlay.setVisible(false);
        showScreen(ScreenNames.CREATE);
    }

    public void fireStatsChanged() {
        pcs.firePropertyChange("stats", null, null);
    }

    public void requestExitUi() {
        requestExit();
    }

    public void addAppListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    public void removeAppListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    public int getCurrentExp() { return currentExp; }

    public void setCurrentCoin(int c) {
        int old = this.currentCoin;
        this.currentCoin = Math.max(0, c);
        pcs.firePropertyChange("coin", old, this.currentCoin);
    }

    public void setCurrentExp(int e) {
        int old = this.currentExp;
        this.currentExp = Math.max(0, e);
        pcs.firePropertyChange("exp", old, this.currentExp);
        pcs.firePropertyChange("stats", null, null);
    }

    private void requestExit() {
        if (!showExitConfirmDialog()) return;
        dispose();
        System.exit(0);
    }

    private boolean showExitConfirmDialog() {
        UIManager.put("OptionPane.background", new Color(245, 245, 245));
        UIManager.put("Panel.background", new Color(245, 245, 245));
        UIManager.put("Button.background", new Color(240, 240, 240));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.setOpaque(false);

        JLabel title = new JLabel("Exit BloodyRPG?");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));

        JLabel subtitle = new JLabel("Your progress lasts for this play session.");
        subtitle.setFont(subtitle.getFont().deriveFont(13f));

        panel.add(title);
        panel.add(Box.createVerticalStrut(6));
        panel.add(subtitle);

        Object[] options = {"Exit", "Cancel"};
        int res = JOptionPane.showOptionDialog(
                this,
                panel,
                "Confirm Exit",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[1]
        );

        return res == 0;
    }

    public boolean spendCoin(int amount) {
        if (amount <= 0 || getCurrentCoin() < amount) return false;
        setCurrentCoin(getCurrentCoin() - amount);
        return true;
    }

    public void addExp(int delta) {
        if (delta > 0) setCurrentExp(getCurrentExp() + delta);
    }

    public void addCoin(int delta) {
        if (delta != 0) setCurrentCoin(getCurrentCoin() + delta);
    }

    private void initExitButton() {
        exitButton = UiKit.createExitButton(this::requestExitUi);
        getLayeredPane().add(exitButton, JLayeredPane.POPUP_LAYER);

        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                positionExitButton();
            }

            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                positionExitButton();
            }
        });

        SwingUtilities.invokeLater(this::positionExitButton);
    }

    private void positionExitButton() {
        if (exitButton == null) return;

        int margin = 12;
        Dimension pref = exitButton.getPreferredSize();

        JLayeredPane lp = getLayeredPane();
        int x = lp.getWidth() - pref.width - margin;
        int y = margin;

        exitButton.setBounds(x, y, pref.width, pref.height);
        exitButton.repaint();
    }

    public int getCurrentCoin() { return currentCoin; }

    public void transitionTo(String screenName) {
        transitionTo(screenName, null);
    }

    public void transitionTo(String screenName, Runnable beforeShow) {
        if (isTransitioning) return;
        isTransitioning = true;

        fadeOverlay.play(() -> {
            if (beforeShow != null) beforeShow.run();
            showScreen(screenName);
        }, () -> {
            isTransitioning = false;
        });
    }

    public void showScreen(String name) {
        if (ScreenNames.MAP.equals(name)) {
            mapPanel.refreshPlayer(this);
        }
        cardLayout.show(root, name);
    }

    public void setSelectedClass(PlayerClass selectedClass) {
        this.selectedClass = selectedClass;
    }

    public PlayerClass getSelectedClass() {
        return selectedClass;
    }

    public void setCurrentUsername(String u) {
        this.currentUsername = u;
    }

    public String getCurrentUsername() {
        return currentUsername;
    }

    public void setCurrentPlayer(Player p) {
        this.currentPlayer = p;
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public Player buildPlayerFromRole(String username, String role) {
        int exp = getCurrentExp();
        int gold = getCurrentCoin();

        if (role == null) role = "";
        switch (role.toUpperCase()) {
            case "WARRIOR":
            case "KNIGHT":
                return new Warrior(username, exp, gold);
            case "ARCHER":
                return new Archer(username, exp, gold);
            case "MAGE":
                return new Mage(username, exp, gold);
            default:
                return new Warrior(username, exp, gold);
        }
    }

    public void openEntrance(String which) {
        transitionTo(which);
    }

    public void openMap() {
        transitionTo("map", mapPanel::resetSpawn);
    }

    private static class FadeOverlay extends JComponent {
        private float alpha = 0f;
        private Timer timer;
        private int holdTicks = 0;

        private Runnable midAction;
        private Runnable endAction;

        private enum Phase { FADE_OUT, HOLD_BLACK, FADE_IN }
        private Phase phase;

        FadeOverlay() {
            setOpaque(false);
            setFocusable(false);
        }

        void play(Runnable midAction, Runnable endAction) {
            this.midAction = midAction;
            this.endAction = endAction;

            alpha = 0f;
            phase = Phase.FADE_OUT;
            holdTicks = 0;

            setVisible(true);

            if (timer != null && timer.isRunning()) timer.stop();

            timer = new Timer(16, e -> tick());
            timer.start();
        }

        private void tick() {
            final float step = 0.08f;

            switch (phase) {
                case FADE_OUT:
                    alpha = Math.min(1f, alpha + step);
                    repaint();
                    if (alpha >= 1f) {
                        if (midAction != null) midAction.run();
                        phase = Phase.HOLD_BLACK;
                        holdTicks = 8;
                    }
                    break;

                case HOLD_BLACK:
                    repaint();
                    holdTicks--;
                    if (holdTicks <= 0) phase = Phase.FADE_IN;
                    break;

                case FADE_IN:
                    alpha = Math.max(0f, alpha - step);
                    repaint();
                    if (alpha <= 0f) {
                        timer.stop();
                        setVisible(false);
                        if (endAction != null) endAction.run();
                    }
                    break;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (alpha <= 0f) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(0, 0, 0, Math.round(alpha * 255)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }
}
