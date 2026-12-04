package miniRPG.ui.screen;

import miniRPG.character.Player;
import miniRPG.ui.asset.AssetLoader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Forge screen for spending gold on permanent-in-session stat upgrades. */
public class UpgradePanel extends JPanel {

    private static final int UPGRADE_COST = 50;

    private final AppFrame frame;
    private final AssetLoader assets = new AssetLoader(UpgradePanel.class);
    private final HudPanel hud = new HudPanel();
    private final JLabel statusLabel = new JLabel("Choose an attribute to improve.", SwingConstants.CENTER);
    private final JLabel attackValue = new JLabel();
    private final JLabel defenseValue = new JLabel();
    private final JLabel healthValue = new JLabel();
    private Image backgroundRaw;

    public UpgradePanel(AppFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        setOpaque(false);
        backgroundRaw = assets.loadRaw("/images/upgrade.png");

        hud.bind(frame);
        UiKit.setFixedSize(hud, UiKit.HUD_SIZE);
        add(createTopBar(), BorderLayout.NORTH);

        JPanel center = UiKit.transparent(new GridBagLayout());
        JPanel content = UiKit.transparent(new BorderLayout(0, 14));
        content.setPreferredSize(new Dimension(690, 360));

        JPanel heading = UiKit.transparent(new GridLayout(0, 1, 0, 5));
        JLabel kicker = new JLabel("THE FORGE");
        UiKit.styleKicker(kicker);
        JLabel title = new JLabel("Shape your build");
        UiKit.styleSectionTitle(title);
        JLabel copy = new JLabel("Invest your hard-earned gold in the stats that fit your playstyle.");
        UiKit.styleBody(copy);
        heading.add(kicker);
        heading.add(title);
        heading.add(copy);
        content.add(heading, BorderLayout.NORTH);

        JPanel cards = UiKit.transparent(new GridLayout(1, 3, 14, 0));
        cards.add(createUpgradeCard("ATTACK", "+2 damage", attackValue, UiKit.DANGER, "Sharpen Weapon", () -> upgradeAttack()));
        cards.add(createUpgradeCard("DEFENSE", "+1 mitigation", defenseValue, UiKit.CYAN, "Reinforce Armor", () -> upgradeDefense()));
        cards.add(createUpgradeCard("MAX HP", "+10 vitality", healthValue, UiKit.SUCCESS, "Reinforce Vitality", () -> upgradeHealth()));
        content.add(cards, BorderLayout.CENTER);

        UiKit.setFont(statusLabel, 12f, true);
        statusLabel.setForeground(UiKit.MUTED);
        content.add(statusLabel, BorderLayout.SOUTH);
        center.add(content);
        add(center, BorderLayout.CENTER);

        JPanel south = UiKit.transparent(new BorderLayout());
        south.setBorder(new EmptyBorder(0, 16, 16, 16));
        south.add(UiKit.bottomRightWrap(UiKit.createGoBackButton(frame::openMap)), BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        addHierarchyListener(e -> {
            if (isShowing()) {
                hud.syncFromFrame(frame);
                refreshStats();
            }
        });
    }

    private JPanel createTopBar() {
        JPanel north = UiKit.transparent(new BorderLayout());
        north.setBorder(new EmptyBorder(16, 16, 0, 16));
        north.add(hud, BorderLayout.WEST);
        north.add(UiKit.pill("THE FORGE  •  CHARACTER UPGRADES", UiKit.ACCENT_BRIGHT), BorderLayout.CENTER);
        return north;
    }

    private JPanel createUpgradeCard(String stat, String benefit, JLabel valueLabel,
                                     Color accent, String actionName, Runnable action) {
        JPanel card = UiKit.card(new BorderLayout(0, 10), 18);
        card.setBorder(new EmptyBorder(16, 14, 14, 14));

        JLabel statLabel = new JLabel(stat, SwingConstants.CENTER);
        statLabel.setForeground(accent);
        UiKit.setFont(statLabel, 12f, true);
        valueLabel.setForeground(UiKit.TEXT);
        UiKit.setFont(valueLabel, 28f, true);

        JLabel benefitLabel = new JLabel(benefit, SwingConstants.CENTER);
        UiKit.styleBody(benefitLabel);
        JPanel copy = UiKit.transparent(new GridLayout(0, 1, 0, 4));
        copy.add(statLabel);
        copy.add(valueLabel);
        copy.add(benefitLabel);
        card.add(copy, BorderLayout.CENTER);

        JButton button = new JButton(actionName);
        UiKit.applySecondary(button);
        UiKit.setFixedSize(button, new Dimension(170, 42));
        button.addActionListener(e -> action.run());
        JPanel buttonWrap = UiKit.transparent(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttonWrap.add(button);
        card.add(buttonWrap, BorderLayout.SOUTH);
        return card;
    }

    private void upgradeAttack() {
        Player player = frame.getCurrentPlayer();
        if (player == null || !frame.spendCoin(UPGRADE_COST)) {
            showInsufficientGold();
            return;
        }
        player.increaseAttack(2);
        showSuccess("Weapon upgraded: +2 attack.");
    }

    private void upgradeDefense() {
        Player player = frame.getCurrentPlayer();
        if (player == null || !frame.spendCoin(UPGRADE_COST)) {
            showInsufficientGold();
            return;
        }
        player.increaseDefense(1);
        showSuccess("Armor reinforced: +1 defense.");
    }

    private void upgradeHealth() {
        Player player = frame.getCurrentPlayer();
        if (player == null || !frame.spendCoin(UPGRADE_COST)) {
            showInsufficientGold();
            return;
        }
        player.increaseMaxHP(10);
        showSuccess("Vitality reinforced: +10 max HP.");
    }

    private void showInsufficientGold() {
        statusLabel.setText("You need 50 gold to use the forge.");
        statusLabel.setForeground(UiKit.DANGER);
    }

    private void showSuccess(String message) {
        statusLabel.setText(message);
        statusLabel.setForeground(UiKit.SUCCESS);
        refreshStats();
    }

    private void refreshStats() {
        Player player = frame.getCurrentPlayer();
        if (player == null) {
            attackValue.setText("—");
            defenseValue.setText("—");
            healthValue.setText("—");
            return;
        }
        attackValue.setText(String.valueOf(player.getAttack()));
        defenseValue.setText(String.valueOf(player.getDefense()));
        healthValue.setText(String.valueOf(player.getMaxHP()));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        UiKit.drawBackdrop(graphics, backgroundRaw, getWidth(), getHeight(), 103);
        super.paintComponent(graphics);
    }
}
