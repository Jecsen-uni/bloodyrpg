package miniRPG.dungeon;

import miniRPG.character.Player;
import miniRPG.monster.Monster;
import miniRPG.monster.MonsterFactory;

public class DungeonController {
    public interface Session {
        Player getPlayer();
        int getCurrentExp();
        void addExp(int delta);
        void addCoin(int delta);
    }

    public enum Result {
        OK,
        REQUEST_MONSTER_TURN,
        REQUEST_AFTER_MONSTER_TURN,
        REQUEST_NEXT_FLOOR,
        PLAYER_DEAD
    }

    private enum Turn { PLAYER, MONSTER, RECOVERY, VICTORY, DEFEAT }

    private final Session session;
    private final BattleContext context = new BattleContext();
    private int floor = 1;
    private Monster monster;
    private Turn turn = Turn.PLAYER;
    private boolean skillUsedThisFloor;

    public DungeonController(Session session) {
        this.session = session;
    }

    public void startNewRun() {
        floor = 1;
        setupFloor();
    }

    public int getFloor() {
        return floor;
    }

    public Monster getMonster() {
        return monster;
    }

    public boolean canAttack() {
        Player player = session.getPlayer();
        return turn == Turn.PLAYER && player != null && player.isAlive()
                && monster != null && monster.isAlive();
    }

    public boolean canUseSkill() {
        return canAttack() && !skillUsedThisFloor && session.getPlayer().getPrimarySkill() != null;
    }

    public String getSkillButtonText() {
        Player player = session.getPlayer();
        if (player == null || player.getPrimarySkill() == null) return "Skill";
        String name = player.getPrimarySkillName();
        return skillUsedThisFloor ? name + "  •  Used" : "Skill: " + name;
    }

    private void setupFloor() {
        Player player = session.getPlayer();
        if (player != null) player.setExp(session.getCurrentExp());
        monster = MonsterFactory.createMonster(floor);
        turn = Turn.PLAYER;
        skillUsedThisFloor = false;
        context.resetFloorEffects();
    }

    public Result useSkill() {
        if (!canUseSkill()) return Result.OK;
        session.getPlayer().usePrimarySkill(context, monster);
        skillUsedThisFloor = true;
        return monster.isAlive() ? Result.OK : finishFloor();
    }

    public Result attack() {
        if (!canAttack()) return Result.OK;
        int damage = Math.max(1, session.getPlayer().getAttack() - monster.getDefense());
        monster.receiveDamage(damage);
        if (!monster.isAlive()) return finishFloor();
        turn = Turn.MONSTER;
        return Result.REQUEST_MONSTER_TURN;
    }

    public Result stepMonsterTurn() {
        if (turn != Turn.MONSTER) return Result.OK;
        Player player = session.getPlayer();
        int damage = Math.max(1, monster.getAttack() - player.getDefense());
        damage = context.modifyMonsterAttackDamage(damage);
        player.receiveDamage(context.modifyIncomingDamageToPlayer(damage));
        turn = player.isAlive() ? Turn.RECOVERY : Turn.DEFEAT;
        return player.isAlive() ? Result.REQUEST_AFTER_MONSTER_TURN : Result.PLAYER_DEAD;
    }

    public void stepAfterMonsterTurn() {
        if (turn == Turn.RECOVERY) turn = Turn.PLAYER;
    }

    private Result finishFloor() {
        turn = Turn.VICTORY;
        int exp = monster.getExpReward();
        if (floor % 5 == 0) exp += 40;
        session.addCoin(10 * floor);
        session.addExp(exp);
        session.getPlayer().setExp(session.getCurrentExp());
        return Result.REQUEST_NEXT_FLOOR;
    }

    public void stepNextFloor() {
        if (turn != Turn.VICTORY) return;
        floor++;
        setupFloor();
    }
}
