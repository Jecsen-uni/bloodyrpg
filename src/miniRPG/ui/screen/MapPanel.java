package miniRPG.ui.screen;

import miniRPG.character.Player;
import miniRPG.map.MapController;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** World map screen with keyboard movement and three interactive entrances. */
public class MapPanel extends JPanel {

    private static final int STEP = 8;
    private static final int TICK_MS = 16;
    // The source art has generous transparent padding. A larger render size keeps
    // the hero readable against the village background without dominating it.
    private static final int SPR_W = 80;
    private static final int SPR_H = 80;
    private static final int ENTR_W = 110;
    private static final int ENTR_H = 70;
    private static final int HUD_MARGIN = 18;

    private final AppFrame frame;
    private final MapController controller;
    private final Set<String> movementKeys = new HashSet<>();

    private Image mapBgRaw;
    private Image playerSprite;
    private Timer timer;
    private boolean spawnPending = true;
    private boolean entranceLocked;

    public MapPanel(AppFrame frame) {
        this.frame = frame;
        this.controller = new MapController(STEP, SPR_W, SPR_H, ENTR_W, ENTR_H);

        setLayout(new BorderLayout());
        setOpaque(false);
        setFocusable(true);
        mapBgRaw = loadImageRaw("/images/map.png");

        frame.addAppListener(event -> repaint());

        bindKeys();
        timer = new Timer(TICK_MS, e -> onTick());

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing()) {
                requestFocusInWindow();
                refreshPlayer(frame);
                if (!timer.isRunning()) timer.start();
            } else {
                clearMovement();
                entranceLocked = false;
                if (timer.isRunning()) timer.stop();
            }
        });
    }

    private void bindKeys() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        bindDirection(inputMap, actionMap, "W", "UP", controller::setUp);
        bindDirection(inputMap, actionMap, "S", "DOWN", controller::setDown);
        bindDirection(inputMap, actionMap, "A", "LEFT", controller::setLeft);
        bindDirection(inputMap, actionMap, "D", "RIGHT", controller::setRight);
    }

    private void bindDirection(InputMap inputMap, ActionMap actionMap, String letter, String arrow,
                               Consumer<Boolean> setDirection) {
        for (String key : new String[]{letter, arrow}) {
            bindKey(inputMap, actionMap, "pressed " + key, () -> {
                movementKeys.add(key);
                setDirection.accept(true);
            });
            bindKey(inputMap, actionMap, "released " + key, () -> {
                movementKeys.remove(key);
                setDirection.accept(movementKeys.contains(letter) || movementKeys.contains(arrow));
            });
        }
    }

    private void bindKey(InputMap inputMap, ActionMap actionMap, String stroke, Runnable action) {
        inputMap.put(KeyStroke.getKeyStroke(stroke), stroke);
        actionMap.put(stroke, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void onTick() {
        if (!isShowing() || entranceLocked) return;

        if (spawnPending && getWidth() > 0 && getHeight() > 0) {
            controller.resetSpawn(getWidth(), getHeight());
            spawnPending = false;
        }

        controller.tick(getWidth(), getHeight());
        String target = controller.consumeEntranceIfAny();
        if (target != null) {
            entranceLocked = true;
            clearMovement();
            frame.openEntrance(target);
            return;
        }
        repaint();
    }

    public void resetSpawn() {
        spawnPending = true;
        entranceLocked = false;
        clearMovement();
        requestFocusInWindow();
    }

    void clearMovement() {
        movementKeys.clear();
        controller.resetInput();
    }

    public void refreshPlayer(AppFrame currentFrame) {
        Player player = currentFrame.getCurrentPlayer();
        playerSprite = player == null ? null : loadScaled(player.getSpritePath(), SPR_W, SPR_H);
    }

    private Image loadScaled(String path, int width, int height) {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            if (input == null) return null;
            Image image = ImageIO.read(input);
            return image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
        } catch (IOException ignored) {
            return null;
        }
    }

    private Image loadImageRaw(String path) {
        try (InputStream input = getClass().getResourceAsStream(path)) {
            return input == null ? null : ImageIO.read(input);
        } catch (IOException ignored) {
            return null;
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        UiKit.drawBackdrop(graphics, mapBgRaw, getWidth(), getHeight(), 24);
        super.paintComponent(graphics);

        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int x = controller.getX();
        int y = controller.getY();
        // A soft, compact contact shadow anchors the character to the path.
        // It sits behind the feet instead of reading as a separate dark platform.
        g2.setColor(new Color(18, 24, 15, 45));
        g2.fillOval(x + 12, y + SPR_H - 15, SPR_W - 24, 13);
        g2.setColor(new Color(18, 24, 15, 55));
        g2.fillOval(x + 21, y + SPR_H - 11, SPR_W - 42, 7);
        if (playerSprite != null) {
            g2.drawImage(playerSprite, x, y, null);
        } else {
            g2.setColor(new Color(220, 220, 220, 180));
            g2.fillRoundRect(x, y, SPR_W, SPR_H, 18, 18);
        }

        drawWaypointHint(g2, controller.getUpgradeBounds(), "FORGE", UiKit.CYAN);
        drawWaypointHint(g2, controller.getShopBounds(), "MARKET", UiKit.ACCENT);
        drawWaypointHint(g2, controller.getDungeonBounds(), "DUNGEON", UiKit.DANGER);

        drawPlayerHud(g2);
        drawLocationBadge(g2);
        drawJourneyCard(g2);
        drawWaypointCard(g2);
        g2.dispose();
    }

    private void drawPlayerHud(Graphics2D g2) {
        int x = HUD_MARGIN;
        int y = HUD_MARGIN;
        int width = 294;
        int height = 116;
        drawPanel(g2, x, y, width, height, 18, new Color(8, 17, 30, 222));

        Player player = frame.getCurrentPlayer();
        String name = frame.getCurrentUsername();
        if (name == null || name.trim().isEmpty()) name = "Wanderer";
        String role = player == null ? "ADVENTURER" : player.getPlayerClass().name() + " CLASS";
        int level = player == null ? (frame.getCurrentExp() / 1000) + 1 : player.getLevel();
        int hp = player == null ? 0 : player.getCurrentHP();
        int maxHp = player == null ? 1 : player.getMaxHP();
        int exp = player == null ? frame.getCurrentExp() % 1000 : player.getExpIntoLevel();

        g2.setColor(UiKit.CYAN);
        g2.fillRoundRect(x + 12, y + 15, 4, height - 30, 4, 4);
        drawClassMedallion(g2, x + 28, y + 20, role);

        drawText(g2, role, x + 78, y + 31, 10, true, UiKit.ACCENT);
        drawText(g2, name.toUpperCase(), x + 78, y + 53, 19, true, UiKit.TEXT);
        drawText(g2, "LEVEL " + level + "   •   " + frame.getCurrentCoin() + " GOLD", x + 78, y + 72, 11, true, UiKit.MUTED);

        drawResourceBar(g2, x + 28, y + 88, 116, 8, hp, maxHp, UiKit.DANGER);
        drawText(g2, "HP " + hp + "/" + maxHp, x + 28, y + 109, 10, true, UiKit.TEXT);
        drawResourceBar(g2, x + 164, y + 88, 102, 8, exp, 1000, UiKit.CYAN);
        drawText(g2, "EXP " + exp + " / 1000", x + 164, y + 109, 10, true, UiKit.TEXT);
    }

    private void drawLocationBadge(Graphics2D g2) {
        int width = 218;
        int height = 72;
        int x = getWidth() - width - 118;
        int y = HUD_MARGIN;
        drawPanel(g2, x, y, width, height, 16, new Color(8, 17, 30, 214));
        drawText(g2, "CURRENT LOCATION", x + 16, y + 22, 10, true, UiKit.CYAN);
        drawText(g2, "NORTHGATE VILLAGE", x + 16, y + 43, 13, true, UiKit.TEXT);
        drawText(g2, "SAFE HAVEN", x + 16, y + 60, 10, true, UiKit.SUCCESS);
    }

    private void drawJourneyCard(Graphics2D g2) {
        int x = HUD_MARGIN;
        int width = 382;
        int height = 82;
        int y = getHeight() - height - HUD_MARGIN;
        drawPanel(g2, x, y, width, height, 16, new Color(8, 17, 30, 220));
        drawText(g2, "JOURNEY LOG", x + 15, y + 22, 10, true, UiKit.ACCENT);
        drawText(g2, "Explore the village landmarks", x + 15, y + 43, 14, true, UiKit.TEXT);
        drawText(g2, "Walk into a marked entrance to travel.", x + 15, y + 64, 11, false, UiKit.MUTED);

        drawKeycap(g2, x + 279, y + 17, "W");
        drawKeycap(g2, x + 261, y + 42, "A");
        drawKeycap(g2, x + 279, y + 42, "S");
        drawKeycap(g2, x + 297, y + 42, "D");
        drawText(g2, "MOVE", x + 326, y + 55, 10, true, UiKit.CYAN);
    }

    private void drawWaypointCard(Graphics2D g2) {
        int width = 222;
        int height = 116;
        int x = getWidth() - width - HUD_MARGIN;
        int y = getHeight() - height - HUD_MARGIN;
        drawPanel(g2, x, y, width, height, 16, new Color(8, 17, 30, 220));
        drawText(g2, "WAYPOINTS", x + 15, y + 22, 10, true, UiKit.ACCENT);
        drawWaypointRow(g2, x + 16, y + 46, UiKit.ACCENT, "MARKET", "Restore your strength");
        drawWaypointRow(g2, x + 16, y + 70, UiKit.CYAN, "FORGE", "Improve your gear");
        drawWaypointRow(g2, x + 16, y + 94, UiKit.DANGER, "DUNGEON", "Face the Shadowfall");
    }

    private void drawWaypointRow(Graphics2D g2, int x, int y, Color color, String title, String subtitle) {
        g2.setColor(color);
        g2.fillOval(x, y - 8, 8, 8);
        drawText(g2, title, x + 15, y, 10, true, UiKit.TEXT);
        drawText(g2, subtitle, x + 78, y, 10, false, UiKit.MUTED);
    }

    private void drawWaypointHint(Graphics2D g2, Rectangle bounds, String label, Color color) {
        if (bounds.width <= 0 || bounds.height <= 0) return;
        int size = 7;
        int x = bounds.x + bounds.width / 2 - size / 2;
        int y = Math.max(128, bounds.y - 10);
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 220));
        g2.fillPolygon(new int[]{x + size / 2, x + size, x + size / 2, x},
                new int[]{y, y + size / 2, y + size, y + size / 2}, 4);
        drawText(g2, label, x + size + 5, y + size, 9, true, new Color(245, 248, 252, 220));
    }

    private void drawClassMedallion(Graphics2D g2, int x, int y, String role) {
        Color accent = role.startsWith("WARRIOR") ? UiKit.DANGER
                : role.startsWith("ARCHER") ? UiKit.SUCCESS : UiKit.CYAN;
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45));
        g2.fillOval(x, y, 38, 38);
        g2.setColor(accent);
        g2.drawOval(x, y, 38, 38);
        String glyph = role.startsWith("WARRIOR") ? "W" : role.startsWith("ARCHER") ? "A" : "M";
        drawCenteredText(g2, glyph, x + 19, y + 25, 16, true, accent);
    }

    private void drawResourceBar(Graphics2D g2, int x, int y, int width, int height,
                                 int value, int max, Color color) {
        g2.setColor(new Color(3, 9, 17, 185));
        g2.fillRoundRect(x, y, width, height, height, height);
        int fill = max <= 0 ? 0 : Math.max(0, Math.min(width, Math.round(width * (value / (float) max))));
        if (fill > 0) {
            g2.setColor(color);
            g2.fillRoundRect(x, y, fill, height, height, height);
        }
        g2.setColor(new Color(236, 247, 255, 70));
        g2.drawRoundRect(x, y, width - 1, height - 1, height, height);
    }

    private void drawKeycap(Graphics2D g2, int x, int y, String key) {
        g2.setColor(new Color(17, 33, 51, 235));
        g2.fillRoundRect(x, y, 15, 15, 4, 4);
        g2.setColor(new Color(166, 191, 218, 130));
        g2.drawRoundRect(x, y, 14, 14, 4, 4);
        drawCenteredText(g2, key, x + 7, y + 11, 9, true, UiKit.TEXT);
    }

    private void drawPanel(Graphics2D g2, int x, int y, int width, int height, int radius, Color fill) {
        g2.setColor(new Color(0, 0, 0, 75));
        g2.fill(new RoundRectangle2D.Float(x + 3, y + 5, width, height, radius, radius));
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Float(x, y, width, height, radius, radius));
        g2.setColor(new Color(166, 191, 218, 105));
        g2.draw(new RoundRectangle2D.Float(x, y, width - 1, height - 1, radius, radius));
    }

    private void drawText(Graphics2D g2, String text, int x, int baseline, float size, boolean bold, Color color) {
        g2.setFont(getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        g2.setColor(color);
        g2.drawString(text, x, baseline);
    }

    private void drawCenteredText(Graphics2D g2, String text, int centerX, int baseline, float size,
                                  boolean bold, Color color) {
        g2.setFont(getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, centerX - metrics.stringWidth(text) / 2, baseline);
    }
}
