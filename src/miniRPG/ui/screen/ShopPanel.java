package miniRPG.ui.screen;

import miniRPG.character.Player;
import miniRPG.ui.asset.AssetLoader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Merchant screen with a small, functional healing purchase. */
public class ShopPanel extends JPanel {

    private static final int HEAL_COST = 25;

    private final AppFrame frame;
    private final AssetLoader assets = new AssetLoader(ShopPanel.class);
    private final HudPanel hud = new HudPanel();
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton purchaseButton = new JButton("Purchase for 25 Gold");
    private Image backgroundRaw;

    public ShopPanel(AppFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        setOpaque(false);
        backgroundRaw = assets.loadRaw("/images/shop.png");

        hud.bind(frame);
        UiKit.setFixedSize(hud, UiKit.HUD_SIZE);
        add(createTopBar(), BorderLayout.NORTH);

        JPanel center = UiKit.transparent(new GridBagLayout());
        JPanel card = UiKit.card(new BorderLayout(0, 16), 24);
        card.setPreferredSize(new Dimension(440, 300));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel heading = UiKit.transparent(new GridLayout(0, 1, 0, 5));
        JLabel kicker = new JLabel("TRADING POST");
        UiKit.styleKicker(kicker);
        JLabel title = new JLabel("The Hearth Market");
        UiKit.styleSectionTitle(title);
        JLabel copy = new JLabel("Prepare for the dungeon before you step through the gate.");
        UiKit.styleBody(copy);
        heading.add(kicker);
        heading.add(title);
        heading.add(copy);
        card.add(heading, BorderLayout.NORTH);

        JPanel item = UiKit.raisedCard(new BorderLayout(14, 0), 18);
        item.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel icon = new JLabel("✦", SwingConstants.CENTER);
        icon.setForeground(UiKit.ACCENT_BRIGHT);
        UiKit.setFont(icon, 28f, true);
        item.add(icon, BorderLayout.WEST);
        JPanel itemCopy = UiKit.transparent(new GridLayout(0, 1, 0, 4));
        JLabel itemTitle = new JLabel("RESTORATION TONIC");
        UiKit.setFont(itemTitle, 13f, true);
        itemTitle.setForeground(UiKit.TEXT);
        JLabel itemDescription = new JLabel("Restore your hero to full health.");
        UiKit.styleBody(itemDescription);
        itemCopy.add(itemTitle);
        itemCopy.add(itemDescription);
        item.add(itemCopy, BorderLayout.CENTER);
        card.add(item, BorderLayout.CENTER);

        JPanel footer = UiKit.transparent(new BorderLayout(0, 7));
        UiKit.setFont(statusLabel, 12f, true);
        statusLabel.setForeground(UiKit.MUTED);
        UiKit.applyPrimary(purchaseButton);
        UiKit.setFixedSize(purchaseButton, new Dimension(240, 44));
        JPanel buttonWrap = UiKit.transparent(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttonWrap.add(purchaseButton);
        footer.add(statusLabel, BorderLayout.NORTH);
        footer.add(buttonWrap, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);

        center.add(card);
        add(center, BorderLayout.CENTER);

        JPanel south = UiKit.transparent(new BorderLayout());
        south.setBorder(new EmptyBorder(0, 16, 16, 16));
        south.add(UiKit.bottomRightWrap(UiKit.createGoBackButton(frame::openMap)), BorderLayout.EAST);
        add(south, BorderLayout.SOUTH);

        purchaseButton.addActionListener(e -> purchaseHeal());
        addHierarchyListener(e -> {
            if (isShowing()) {
                hud.syncFromFrame(frame);
                refreshState();
            }
        });
    }

    private JPanel createTopBar() {
        JPanel north = UiKit.transparent(new BorderLayout());
        north.setBorder(new EmptyBorder(16, 16, 0, 16));
        north.add(hud, BorderLayout.WEST);
        north.add(UiKit.pill("THE HEARTH MARKET  •  SUPPLIES", UiKit.ACCENT_BRIGHT), BorderLayout.CENTER);
        return north;
    }

    private void purchaseHeal() {
        Player player = frame.getCurrentPlayer();
        if (player == null) return;
        if (player.getCurrentHP() >= player.getMaxHP()) {
            statusLabel.setText("Your health is already full.");
            statusLabel.setForeground(UiKit.CYAN);
            return;
        }
        if (!frame.spendCoin(HEAL_COST)) {
            statusLabel.setText("You need 25 gold for this tonic.");
            statusLabel.setForeground(UiKit.DANGER);
            return;
        }

        player.restoreFull();
        statusLabel.setText("Restored to full health. Good luck in the dungeon.");
        statusLabel.setForeground(UiKit.SUCCESS);
        refreshState();
    }

    private void refreshState() {
        Player player = frame.getCurrentPlayer();
        if (player == null) {
            purchaseButton.setEnabled(false);
            return;
        }
        purchaseButton.setEnabled(player.getCurrentHP() < player.getMaxHP() && frame.getCurrentCoin() >= HEAL_COST);
        if (player.getCurrentHP() >= player.getMaxHP()) {
            purchaseButton.setText("Health already full");
        } else {
            purchaseButton.setText("Purchase for 25 Gold");
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        UiKit.drawBackdrop(graphics, backgroundRaw, getWidth(), getHeight(), 92);
        super.paintComponent(graphics);
    }
}
