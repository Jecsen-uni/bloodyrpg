package miniRPG.ui.screen;

import miniRPG.character.Archer;
import miniRPG.character.Mage;
import miniRPG.character.Player;
import miniRPG.character.Warrior;
import miniRPG.data.PlayerClass;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.net.URL;

/** Class selection screen shown when a new play session begins. */
public class CreateCharacterPanel extends JPanel {

    private PlayerClass selectedClass;
    private final JLabel selectionLabel = new JLabel("Choose a class to begin.");
    private final JButton confirmButton = new JButton("Start Adventure");
    private final Image background = UiKit.loadImage(CreateCharacterPanel.class, "/images/map.png");

    private JPanel warriorCard;
    private JPanel archerCard;
    private JPanel mageCard;

    public CreateCharacterPanel(AppFrame frame) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(30, 44, 26, 44));

        JPanel header = UiKit.transparent(new BorderLayout());
        JPanel heading = UiKit.transparent(new GridLayout(0, 1, 0, 5));
        JLabel title = new JLabel("BloodyRPG");
        UiKit.styleTitle(title);
        JLabel subtitle = new JLabel("Choose a class to begin your adventure in Northgate Village.");
        UiKit.styleBody(subtitle);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        JPanel cards = UiKit.transparent(new GridLayout(1, 3, 16, 0));
        warriorCard = createClassCard("WARRIOR", "Frontline guardian", "/images/warrior.png",
                "HP 180", "ATK 12", "DEF 10", "Bash", PlayerClass.WARRIOR);
        archerCard = createClassCard("ARCHER", "Precision striker", "/images/archer.png",
                "HP 140", "ATK 14", "DEF 7", "Spirit Arrow", PlayerClass.ARCHER);
        mageCard = createClassCard("MAGE", "Arcane tactician", "/images/mage.png",
                "HP 120", "ATK 16", "DEF 6", "Conceal", PlayerClass.MAGE);
        cards.add(warriorCard);
        cards.add(archerCard);
        cards.add(mageCard);
        add(cards, BorderLayout.CENTER);

        JPanel footer = UiKit.transparent(new BorderLayout(18, 0));
        selectionLabel.setForeground(UiKit.MUTED);
        UiKit.setFont(selectionLabel, 12f, false);
        footer.add(selectionLabel, BorderLayout.WEST);

        JPanel actions = UiKit.transparent(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        UiKit.applyPrimary(confirmButton);
        UiKit.setFixedSize(confirmButton, new Dimension(170, 42));
        confirmButton.setEnabled(false);
        actions.add(confirmButton);
        footer.add(actions, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        confirmButton.addActionListener(e -> confirmSelection(frame));

        styleCard(warriorCard, false);
        styleCard(archerCard, false);
        styleCard(mageCard, false);
    }

    private JPanel createClassCard(String title, String subtitle, String resourcePath,
                                   String hp, String attack, String defense, String skill,
                                   PlayerClass playerClass) {
        JPanel card = UiKit.card(new BorderLayout(0, 12), 20);
        card.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel heading = UiKit.transparent(new GridLayout(0, 1, 0, 2));
        JLabel name = new JLabel(title);
        UiKit.setFont(name, 17f, true);
        name.setForeground(UiKit.TEXT);
        JLabel role = new JLabel(subtitle);
        UiKit.styleBody(role);
        heading.add(name);
        heading.add(role);
        card.add(heading, BorderLayout.NORTH);

        JButton portrait = new JButton(title);
        UiKit.applyClassButton(portrait);
        URL url = getClass().getResource(resourcePath);
        if (url != null) {
            ImageIcon icon = new ImageIcon(url);
            Image scaled = icon.getImage().getScaledInstance(154, 154, Image.SCALE_SMOOTH);
            portrait.setIcon(new ImageIcon(scaled));
            portrait.setHorizontalTextPosition(SwingConstants.CENTER);
            portrait.setVerticalTextPosition(SwingConstants.BOTTOM);
        }
        card.add(portrait, BorderLayout.CENTER);

        JPanel stats = UiKit.transparent(new GridLayout(0, 1, 0, 4));
        stats.add(statLabel(hp, UiKit.SUCCESS));
        stats.add(statLabel(attack, UiKit.DANGER));
        stats.add(statLabel(defense, UiKit.CYAN));
        JLabel skillLabel = new JLabel("SKILL  " + skill);
        skillLabel.setForeground(UiKit.ACCENT_BRIGHT);
        UiKit.setFont(skillLabel, 12f, true);
        stats.add(Box.createVerticalStrut(3));
        stats.add(skillLabel);
        card.add(stats, BorderLayout.SOUTH);

        portrait.addActionListener(e -> setSelection(playerClass));
        card.setToolTipText("Select " + title.toLowerCase() + "");
        return card;
    }

    private JLabel statLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        UiKit.setFont(label, 12f, true);
        return label;
    }

    private void setSelection(PlayerClass playerClass) {
        selectedClass = playerClass;
        styleCard(warriorCard, playerClass == PlayerClass.WARRIOR);
        styleCard(archerCard, playerClass == PlayerClass.ARCHER);
        styleCard(mageCard, playerClass == PlayerClass.MAGE);
        confirmButton.setEnabled(true);
        selectionLabel.setText("Selected " + prettyClass(playerClass));
    }

    private void styleCard(JPanel card, boolean selected) {
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(selected ? UiKit.ACCENT : new Color(146, 172, 201, 90), selected ? 2 : 1, true),
                new EmptyBorder(13, 13, 13, 13)
        ));
        card.repaint();
    }

    private String prettyClass(PlayerClass value) {
        String raw = value.name().toLowerCase();
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private void confirmSelection(AppFrame frame) {
        if (selectedClass == null) return;

        String username = frame.getCurrentUsername();
        if (username == null || username.trim().isEmpty()) username = "Player";

        confirmButton.setEnabled(false);
        frame.setCurrentCoin(0);
        frame.setCurrentExp(0);

        int exp = 0;
        Player player;
        switch (selectedClass) {
            case WARRIOR: player = new Warrior(username, exp, frame.getCurrentCoin()); break;
            case ARCHER: player = new Archer(username, exp, frame.getCurrentCoin()); break;
            case MAGE: player = new Mage(username, exp, frame.getCurrentCoin()); break;
            default: player = new Warrior(username, exp, frame.getCurrentCoin());
        }

        frame.setSelectedClass(selectedClass);
        frame.setCurrentPlayer(player);
        frame.openMap();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        UiKit.drawBackdrop(graphics, background, getWidth(), getHeight(), 105);
        super.paintComponent(graphics);
    }
}
