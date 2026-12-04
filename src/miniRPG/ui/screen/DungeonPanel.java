package miniRPG.ui.screen;

import miniRPG.character.Player;
import miniRPG.dungeon.DungeonController;
import miniRPG.monster.Monster;
import miniRPG.ui.asset.AssetLoader;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/** Turn-based combat screen. */
public class DungeonPanel extends JPanel implements DungeonController.Session {

    private static final int SPR_W = 132;
    private static final int SPR_H = 132;

    private final AppFrame frame;
    private final AssetLoader assets = new AssetLoader(DungeonPanel.class);
    private final DungeonController controller;
    private final HudPanel hud = new HudPanel();
    private final JButton attackButton = new JButton("Attack");
    private final JButton skillButton = new JButton("Skill");
    private final JButton backButton;
    private final JLabel floorLabel = new JLabel("FLOOR 1", SwingConstants.CENTER);
    private final JLabel statusLabel = new JLabel("Your turn  •  Choose an action", SwingConstants.CENTER);
    private final JLabel skillHintLabel = new JLabel(" ", SwingConstants.CENTER);

    private Image backgroundRaw;
    private Image playerSprite;
    private Image monsterSprite;

    private float fadeAlpha;
    private Timer fadeTimer;
    private Timer turnTimer;
    private int holdTicks;
    private Runnable fadeMid;
    private Runnable fadeEnd;

    private enum FadePhase { OUT, HOLD, IN }
    private FadePhase fadePhase;

    public DungeonPanel(AppFrame frame) {
        this.frame = frame;
        this.controller = new DungeonController(this);
        setLayout(new BorderLayout());
        setOpaque(false);
        backgroundRaw = assets.loadRaw("/images/dungeon.png");

        hud.bind(frame);
        UiKit.setFixedSize(hud, UiKit.HUD_SIZE);

        JPanel north = UiKit.transparent(null);
        north.setPreferredSize(new Dimension(0, 114));
        north.add(hud);
        JPanel floorBadge = createFloorBadge();
        north.add(floorBadge);
        Runnable layoutDungeonHeader = () -> {
            Dimension hudSize = hud.getPreferredSize();
            hud.setBounds(16, 16, hudSize.width, hudSize.height);

            Dimension badgeSize = floorBadge.getPreferredSize();
            floorBadge.setBounds(Math.max(0, (north.getWidth() - badgeSize.width) / 2), 16,
                    badgeSize.width, badgeSize.height);
        };
        north.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                layoutDungeonHeader.run();
            }
        });
        SwingUtilities.invokeLater(layoutDungeonHeader);
        add(north, BorderLayout.NORTH);

        UiKit.applyPrimary(attackButton);
        UiKit.setFixedSize(attackButton, new Dimension(174, 48));
        UiKit.applySecondary(skillButton);
        UiKit.setFixedSize(skillButton, new Dimension(236, 48));
        attackButton.addActionListener(e -> onAttackClicked());
        skillButton.addActionListener(e -> onSkillClicked());

        backButton = UiKit.createGoBackButton(frame::openMap);
        backButton.setToolTipText("Leave the run with your current health and rewards");

        JPanel commandCard = UiKit.card(new BorderLayout(0, 8), 18);
        commandCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        UiKit.setFixedSize(commandCard, new Dimension(510, 122));
        UiKit.setFont(statusLabel, 13f, true);
        statusLabel.setForeground(UiKit.TEXT);
        UiKit.setFont(skillHintLabel, 11f, false);
        skillHintLabel.setForeground(UiKit.MUTED);
        JPanel buttons = UiKit.transparent(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.add(skillButton);
        buttons.add(attackButton);
        commandCard.add(statusLabel, BorderLayout.NORTH);
        commandCard.add(skillHintLabel, BorderLayout.CENTER);
        commandCard.add(buttons, BorderLayout.SOUTH);

        JPanel south = UiKit.transparent(null);
        south.setPreferredSize(new Dimension(0, 140));
        south.add(commandCard);
        south.add(backButton);
        Runnable layoutBattleDock = () -> {
            int commandX = Math.max(16, (south.getWidth() - commandCard.getPreferredSize().width) / 2);
            int commandY = Math.max(0, south.getHeight() - commandCard.getPreferredSize().height - 10);
            commandCard.setBounds(commandX, commandY,
                    commandCard.getPreferredSize().width, commandCard.getPreferredSize().height);

            Dimension backSize = backButton.getPreferredSize();
            backButton.setBounds(Math.max(16, south.getWidth() - backSize.width - 16),
                    Math.max(0, south.getHeight() - backSize.height - 16),
                    backSize.width, backSize.height);
        };
        south.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                layoutBattleDock.run();
            }
        });
        SwingUtilities.invokeLater(layoutBattleDock);
        add(south, BorderLayout.SOUTH);

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing()) {
                hud.syncFromFrame(frame);
                controller.startNewRun();
                refreshFromController();
                setStatus("Your turn  •  Choose an action", UiKit.TEXT);
            } else {
                if (turnTimer != null) turnTimer.stop();
                if (fadeTimer != null) fadeTimer.stop();
                fadeAlpha = 0f;
            }
        });
    }

    private JPanel createFloorBadge() {
        JPanel badge = UiKit.card(new GridLayout(0, 1, 0, 2), 18);
        badge.setBorder(new EmptyBorder(10, 28, 10, 28));
        JLabel chapter = new JLabel("DUNGEON RUN", SwingConstants.CENTER);
        UiKit.styleKicker(chapter);
        UiKit.setFont(floorLabel, 17f, true);
        floorLabel.setForeground(UiKit.TEXT);
        badge.add(chapter);
        badge.add(floorLabel);
        return badge;
    }

    private void onSkillClicked() {
        if (!controller.canUseSkill() || fadeAlpha > 0f) return;
        int previousHp = controller.getMonster().getCurrentHP();
        DungeonController.Result result = controller.useSkill();
        refreshFromController();
        repaint();

        if (result == DungeonController.Result.REQUEST_NEXT_FLOOR) {
            setStatus("Victory  •  Preparing the next floor", UiKit.SUCCESS);
            playLocalFade(() -> {
                controller.stepNextFloor();
                refreshFromController();
                setStatus("Your turn  •  Choose an action", UiKit.TEXT);
            }, null);
        } else {
            int damage = previousHp - controller.getMonster().getCurrentHP();
            String skill = frame.getCurrentPlayer().getPrimarySkillName();
            setStatus(damage > 0 ? skill + " dealt " + damage + " damage" : skill + " is ready for the next hit",
                    UiKit.CYAN);
        }
    }

    private void onAttackClicked() {
        if (!controller.canAttack() || fadeAlpha > 0f) return;
        int previousHp = controller.getMonster().getCurrentHP();
        DungeonController.Result result = controller.attack();
        refreshFromController();
        repaint();

        if (result == DungeonController.Result.REQUEST_MONSTER_TURN) {
            int damage = previousHp - controller.getMonster().getCurrentHP();
            setStatus("You dealt " + damage + " damage  •  Enemy turn", UiKit.ACCENT_BRIGHT);
            timerOnce(500, this::doMonsterTurn);
        } else if (result == DungeonController.Result.REQUEST_NEXT_FLOOR) {
            setStatus("Victory  •  Preparing the next floor", UiKit.SUCCESS);
            playLocalFade(() -> {
                controller.stepNextFloor();
                refreshFromController();
                setStatus("Your turn  •  Choose an action", UiKit.TEXT);
            }, null);
        }
    }

    private void doMonsterTurn() {
        Player player = frame.getCurrentPlayer();
        int previousHp = player.getCurrentHP();
        DungeonController.Result result = controller.stepMonsterTurn();
        refreshFromController();
        repaint();

        if (result == DungeonController.Result.PLAYER_DEAD) {
            setStatus("Defeated  •  Returning to the village", UiKit.DANGER);
            timerOnce(850, () -> {
                player.restoreFull();
                frame.openMap();
            });
            return;
        }

        if (result == DungeonController.Result.REQUEST_AFTER_MONSTER_TURN) {
            int damage = previousHp - player.getCurrentHP();
            setStatus(damage == 0 ? "You avoided the hit" : "You took " + damage + " damage", UiKit.DANGER);
            timerOnce(500, () -> {
                controller.stepAfterMonsterTurn();
                refreshFromController();
                setStatus("Your turn  •  Choose an action", UiKit.TEXT);
                repaint();
            });
        }
    }

    private void refreshFromController() {
        int floor = controller.getFloor();
        floorLabel.setText((floor % 5 == 0 ? "BOSS  •  FLOOR " : "FLOOR ") + floor);
        Player player = frame.getCurrentPlayer();
        Monster monster = controller.getMonster();

        playerSprite = player == null ? null : assets.loadScaled(player.getSpritePath(), SPR_W, SPR_H, Image.SCALE_SMOOTH);
        monsterSprite = monster == null ? null : assets.loadScaled(monster.getSpritePath(), SPR_W, SPR_H, Image.SCALE_SMOOTH);

        boolean ready = fadeAlpha == 0f;
        attackButton.setEnabled(ready && controller.canAttack());
        backButton.setEnabled(ready && controller.canAttack());
        skillButton.setText(controller.getSkillButtonText());
        skillButton.setEnabled(ready && controller.canUseSkill());
        if (player != null && player.getPrimarySkill() != null) {
            skillHintLabel.setText(player.getPrimarySkill().getDescription());
        } else {
            skillHintLabel.setText("No skill equipped");
        }
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setForeground(color);
    }

    @Override
    public Player getPlayer() {
        return frame.getCurrentPlayer();
    }

    @Override
    public int getCurrentExp() {
        return frame.getCurrentExp();
    }

    @Override
    public void addExp(int delta) {
        frame.addExp(delta);
    }

    @Override
    public void addCoin(int delta) {
        frame.addCoin(delta);
    }

    private void timerOnce(int milliseconds, Runnable action) {
        if (turnTimer != null) turnTimer.stop();
        turnTimer = new Timer(milliseconds, e -> {
            if (isShowing()) action.run();
        });
        turnTimer.setRepeats(false);
        turnTimer.start();
    }

    private void playLocalFade(Runnable midAction, Runnable endAction) {
        fadeMid = midAction;
        fadeEnd = endAction;
        fadeAlpha = 0f;
        fadePhase = FadePhase.OUT;
        holdTicks = 0;

        if (fadeTimer != null && fadeTimer.isRunning()) fadeTimer.stop();
        fadeTimer = new Timer(16, e -> tickFade());
        fadeTimer.start();
    }

    private void tickFade() {
        final float step = 0.08f;
        switch (fadePhase) {
            case OUT:
                fadeAlpha = Math.min(1f, fadeAlpha + step);
                repaint();
                if (fadeAlpha >= 1f) {
                    if (fadeMid != null) fadeMid.run();
                    fadePhase = FadePhase.HOLD;
                    holdTicks = 8;
                }
                break;
            case HOLD:
                repaint();
                holdTicks--;
                if (holdTicks <= 0) fadePhase = FadePhase.IN;
                break;
            case IN:
                fadeAlpha = Math.max(0f, fadeAlpha - step);
                repaint();
                if (fadeAlpha <= 0f) {
                    fadeTimer.stop();
                    refreshFromController();
                    if (fadeEnd != null) fadeEnd.run();
                }
                break;
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        UiKit.drawBackdrop(graphics, backgroundRaw, getWidth(), getHeight(), 76);
        super.paintComponent(graphics);

        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Player player = frame.getCurrentPlayer();
        Monster monster = controller.getMonster();
        int sceneY = Math.max(168, getHeight() / 2 - 90);
        int playerX = Math.max(80, getWidth() / 5 - SPR_W / 2);
        int monsterX = Math.min(getWidth() - SPR_W - 80, getWidth() * 4 / 5 - SPR_W / 2);

        drawCombatant(g2, player == null ? "Hero" : player.getName(),
                player == null ? "PLAYER" : player.getPlayerClass().name(),
                playerSprite, playerX, sceneY, player == null ? 0 : player.getCurrentHP(),
                player == null ? 1 : player.getMaxHP(), true);
        drawCombatant(g2, monster == null ? "Unknown" : monster.getName(),
                monster == null ? "ENEMY" : monster.getMonsterType().name().replace('_', ' '),
                monsterSprite, monsterX, sceneY, monster == null ? 0 : monster.getCurrentHP(),
                monster == null ? 1 : monster.getMaxHP(), false);

        drawVersusBadge(g2, getWidth() / 2, sceneY + 57);
        g2.dispose();
    }

    @Override
    public void paint(Graphics graphics) {
        super.paint(graphics);
        if (fadeAlpha > 0f) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setColor(new Color(0, 0, 0, Math.round(fadeAlpha * 255)));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    private void drawCombatant(Graphics2D g2, String name, String tag, Image sprite,
                               int x, int y, int currentHp, int maxHp, boolean playerSide) {
        int panelX = x - 30;
        int panelY = y - 52;
        int panelWidth = SPR_W + 60;
        int panelHeight = SPR_H + 132;
        UiKit.drawShadow(g2, panelX, panelY, panelWidth, panelHeight, 22);
        UiKit.drawGlass(g2, panelX, panelY, panelWidth, panelHeight, 22);

        g2.setColor(playerSide ? UiKit.CYAN : UiKit.DANGER);
        g2.fillRoundRect(panelX + 14, panelY + 13, 4, 32, 4, 4);

        g2.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g2.setColor(playerSide ? UiKit.CYAN : UiKit.DANGER);
        String upperTag = tag.toUpperCase();
        g2.drawString(upperTag, panelX + 28, panelY + 23);
        g2.setFont(getFont().deriveFont(Font.BOLD, 16f));
        g2.setColor(UiKit.TEXT);
        FontMetrics nameMetrics = g2.getFontMetrics();
        g2.drawString(name, panelX + (panelWidth - nameMetrics.stringWidth(name)) / 2, panelY + 47);

        g2.setColor(new Color(0, 0, 0, 64));
        g2.fillOval(x + 21, y + SPR_H - 18, SPR_W - 42, 13);
        g2.setColor(new Color(0, 0, 0, 58));
        g2.fillOval(x + 36, y + SPR_H - 13, SPR_W - 72, 8);
        if (sprite != null) {
            g2.drawImage(sprite, x, y, null);
        } else {
            g2.setColor(new Color(210, 220, 230, 150));
            g2.fillRoundRect(x, y, SPR_W, SPR_H, 18, 18);
        }
        drawHpBar(g2, panelX + 14, y + SPR_H + 10, panelWidth - 28, 12, currentHp, maxHp, playerSide);
    }

    private void drawHpBar(Graphics2D g2, int x, int y, int width, int height,
                           int current, int max, boolean playerSide) {
        float percent = max <= 0 ? 0f : Math.max(0f, Math.min(1f, current / (float) max));
        g2.setColor(new Color(0, 0, 0, 155));
        g2.fillRoundRect(x, y, width, height + 23, 12, 12);
        g2.setColor(new Color(255, 255, 255, 40));
        g2.fillRoundRect(x + 5, y + 5, width - 10, height, 8, 8);
        g2.setColor(playerSide ? UiKit.CYAN : UiKit.DANGER);
        g2.fillRoundRect(x + 5, y + 5, Math.round((width - 10) * percent), height, 8, 8);

        String value = current + " / " + max;
        g2.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g2.setColor(UiKit.TEXT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(value, x + (width - metrics.stringWidth(value)) / 2, y + height + 19);
    }

    private void drawVersusBadge(Graphics2D g2, int centerX, int centerY) {
        int size = 48;
        int x = centerX - size / 2;
        int y = centerY - size / 2;
        g2.setColor(new Color(4, 10, 19, 205));
        g2.fillOval(x, y, size, size);
        g2.setColor(new Color(247, 190, 76, 160));
        g2.drawOval(x, y, size - 1, size - 1);
        g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
        g2.setColor(UiKit.ACCENT_BRIGHT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString("VS", centerX - metrics.stringWidth("VS") / 2, centerY + 5);
    }
}
