import miniRPG.character.Mage;
import miniRPG.character.Player;
import miniRPG.character.Warrior;
import miniRPG.dungeon.DungeonController;
import miniRPG.map.MapController;
import miniRPG.monster.bosses.CorruptedSlime;

import static miniRPG.dungeon.DungeonController.Result.*;

public class BloodyRpgSmoke {
    public static void main(String[] args) {
        testMovement();
        testCombatTurns();
        testFloorRewards();
        System.out.println("Passed movement, turn ordering, skill effects, health carryover, defeat, and boss rewards.");
    }

    private static void testMovement() {
        MapController map = new MapController(8, 80, 80, 110, 70);
        map.resetSpawn(960, 640);
        int x = map.getX();
        int y = map.getY();
        map.setUp(true);
        map.setRight(true);
        map.tick(960, 640);
        check(map.getX() - x == 6 && y - map.getY() == 6, "Diagonal movement");
        map.resetInput();
        map.resetSpawn(960, 640);
        map.setRight(true);
        for (int i = 0; i < 100 && map.getX() < 610; i++) map.tick(960, 640);
        check(map.consumeEntranceIfAny() == null, "No entrance in the middle of the village");
        for (int i = 0; i < 30; i++) {
            map.tick(960, 640);
            if ("dungeon".equals(map.consumeEntranceIfAny())) return;
        }
        throw new AssertionError("Dungeon entrance activates");
    }

    private static void testCombatTurns() {
        Player player = new Mage("Smoke", 0, 0);
        DungeonController battle = new DungeonController(new Session(player));
        battle.startNewRun();
        int hp = player.getCurrentHP();
        check(battle.stepMonsterTurn() == OK && player.getCurrentHP() == hp, "Monster cannot move first");
        check(battle.useSkill() == OK && !battle.canUseSkill(), "One skill use per floor");
        battle.getMonster().restoreFull();
        check(battle.attack() == REQUEST_MONSTER_TURN, "Attack hands over the turn");
        check(!battle.canAttack() && !battle.canUseSkill(), "Commands locked during enemy turn");
        check(battle.stepMonsterTurn() == REQUEST_AFTER_MONSTER_TURN, "Enemy turn resolves");
        check(player.getCurrentHP() == hp, "Conceal blocks the next hit");
        check(battle.stepMonsterTurn() == OK, "Enemy cannot hit twice");
        battle.stepAfterMonsterTurn();
        battle.getMonster().restoreFull();
        player.receiveDamage(player.getCurrentHP() - 1);
        check(battle.attack() == REQUEST_MONSTER_TURN, "Next player turn is active");
        check(battle.stepMonsterTurn() == PLAYER_DEAD, "Defeat reported");
        battle.stepAfterMonsterTurn();
        check(!battle.canAttack(), "Defeat locks the run");
    }

    private static void testFloorRewards() {
        Player player = new Warrior("Smoke", 0, 0);
        Session session = new Session(player);
        DungeonController battle = new DungeonController(session);
        player.receiveDamage(10);
        int woundedHp = player.getCurrentHP();
        battle.startNewRun();
        check(player.getCurrentHP() == woundedHp, "Entering dungeon preserves health");
        battle.stepNextFloor();
        check(battle.getFloor() == 1, "Floor advances only after victory");
        for (int floor = 1; floor <= 35; floor++) {
            boolean boss = floor % 5 == 0;
            check((battle.getMonster() instanceof CorruptedSlime) == boss, "Boss cadence on floor " + floor);
            int initialGold = session.gold;
            int initialExp = session.exp;
            int reward = battle.getMonster().getExpReward() + (boss ? 40 : 0);
            battle.getMonster().receiveDamage(battle.getMonster().getCurrentHP() - 1);
            check(battle.useSkill() == REQUEST_NEXT_FLOOR, "Lethal skill wins the floor");
            check(!battle.canAttack() && battle.attack() == OK, "Victory locks commands");
            check(session.gold == initialGold + 10 * floor && session.exp == initialExp + reward, "Reward granted once");
            int hpAfterVictory = player.getCurrentHP();
            battle.stepNextFloor();
            check(battle.getFloor() == floor + 1 && battle.canUseSkill(), "Next floor resets the skill");
            check(player.getCurrentHP() == hpAfterVictory, "Changing floors preserves wounds");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Session implements DungeonController.Session {
        private final Player player;
        private int exp;
        private int gold;

        private Session(Player player) {
            this.player = player;
        }

        public Player getPlayer() { return player; }
        public int getCurrentExp() { return exp; }
        public void addExp(int amount) { exp += amount; }
        public void addCoin(int amount) { gold += amount; }
    }
}
