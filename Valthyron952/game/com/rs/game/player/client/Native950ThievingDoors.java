package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Pickable doors (wiki "Thieving" #Pickable doors). Bound by object id <em>and</em> coordinate,
 * because ids 2552-2559 are reused all over the world; the placements come from a sweep of the live
 * 950 map. The 910 {@code Thieving.pickDoor} routine is not reused: it is wired only into the legacy
 * Wilderness controller and applies a hard-coded difficulty and a "numb fingers" penalty that the
 * wiki does not describe.
 *
 * <p>Doors do <em>not</em> use the Thieving pickpocket curve. Every door article publishes its own
 * {@code low}/{@code high} pair(s) and states that the lock (and the trap, where one exists) is
 * decided by "two successive {@link Native950ThievingChance#statRandomBasisPoints skilling success
 * chance} rolls", so that is what is used here; the pairs live in
 * {@code resources/native950/thieving-doors-950.tsv}.</p>
 */
public final class Native950ThievingDoors {

    private static final Map<String, Door> DOORS = new LinkedHashMap<>();
    private static final int PICK_ANIMATION = 881;
    /** How long a picked door stays open, matching the engine's ordinary door timer. */
    private static final long OPEN_MILLIS = 60000L;

    static {
        for (String[] r : Native950ThievingAssets.rows("thieving-doors-950.tsv")) {
            Door d = new Door(r);
            DOORS.put(key(d.objectId, d.x, d.y, d.plane), d);
        }
    }

    private Native950ThievingDoors() {
    }

    private static String key(int id, int x, int y, int plane) {
        return id + ":" + x + ":" + y + ":" + plane;
    }

    public static final class Door {
        public final String key;
        public final int level, objectId, x, y, plane, trapPercent, trapLow, trapHigh;
        public final double xp, failXp;
        public final boolean lockpickRequired;
        /** {low,high} per consecutive-failure step; {@code null} entry = the article says "guaranteed". */
        private final int[][] chancePairs, lockpickChancePairs;
        Door(String[] r) {
            key = r[0]; level = Integer.parseInt(r[1]); xp = Double.parseDouble(r[2]);
            lockpickRequired = "1".equals(r[3]); objectId = Integer.parseInt(r[4]);
            x = Integer.parseInt(r[5]); y = Integer.parseInt(r[6]); plane = Integer.parseInt(r[7]);
            failXp = Double.parseDouble(r[8]); trapPercent = Integer.parseInt(r[9]);
            trapLow = Integer.parseInt(r[10]); trapHigh = Integer.parseInt(r[11]);
            chancePairs = pairs(r[12]); lockpickChancePairs = pairs(r[13]);
        }
        private static int[][] pairs(String csv) {
            if (csv == null || csv.trim().isEmpty() || "-".equals(csv.trim())) return null;
            String[] parts = csv.trim().split(";");
            int[][] out = new int[parts.length][];
            for (int i = 0; i < parts.length; i++) {
                String p = parts[i].trim();
                if ("guaranteed".equalsIgnoreCase(p)) { out[i] = null; continue; }
                String[] lh = p.split(",");
                out[i] = new int[] { Integer.parseInt(lh[0].trim()), Integer.parseInt(lh[1].trim()) };
            }
            return out;
        }
        /** How many distinct published steps the stacking failure bonus has. */
        public int chanceSteps(boolean lockpick) {
            int[][] list = list(lockpick);
            return list == null ? 0 : list.length;
        }
        private int[][] list(boolean lockpick) {
            return lockpick && lockpickChancePairs != null ? lockpickChancePairs : chancePairs;
        }
        /**
         * The published skilling-success chance of this attempt, in basis points. {@code failures} is
         * the number of consecutive failed attempts already made on this door; the last published pair
         * is reused once the stack is exhausted.
         */
        public int chance(int thievingLevel, int failures, boolean lockpick, double boostPercent) {
            int[][] list = list(lockpick);
            if (list == null || list.length == 0) return 10000;
            int[] pair = list[Math.max(0, Math.min(list.length - 1, failures))];
            if (pair == null) return 10000; // the article states this attempt cannot fail
            return Native950ThievingChance.statRandomBasisPoints(thievingLevel, pair[0], pair[1], boostPercent);
        }
        /** The published "Disarming the trap" chance, in basis points; 10000 when no trap is published. */
        public int trapDisarmChance(int thievingLevel, double boostPercent) {
            if (trapPercent <= 0 || trapHigh <= 0) return 10000;
            return Native950ThievingChance.statRandomBasisPoints(thievingLevel, trapLow, trapHigh, boostPercent);
        }
        /** Wiki: the trap roll carries no level requirement, so it is a requirement-1 skilling roll. */
        public int trapDamage(int maxHitpoints) {
            return trapPercent <= 0 ? 0 : (int) Math.floor(maxHitpoints * (trapPercent / 100.0));
        }
    }

    public static java.util.Collection<Door> doors() { return Collections.unmodifiableCollection(DOORS.values()); }

    /** The wiki row for this exact placement, or null. */
    public static Door door(WorldObject o) {
        if (o == null) return null;
        return DOORS.get(key(o.getId(), o.getX(), o.getY(), o.getPlane()));
    }

    static boolean isPickOption(String option) {
        return "Pick-lock".equalsIgnoreCase(option) || "Pick lock".equalsIgnoreCase(option);
    }

    public static boolean accepts(WorldObject o, int option) {
        Door door = door(o);
        if (door == null || option < 1 || option > 5 || !Native950ThievingAssets.object(o.getId())) return false;
        ObjectDefinitions d = o.getDefinitions();
        return d != null && d.loaded && d.options != null && option <= d.options.length && isPickOption(d.options[option - 1]);
    }

    /** Wiki: three of the ten doors need a lockpick; the master thief's lockpick also satisfies it. */
    static boolean hasLockpick(Player p) {
        return p.getInventory() != null
                && ((p.getInventory().containsItem(Native950ThievingChance.LOCKPICK, 1)
                        && Native950ThievingAssets.item(Native950ThievingChance.LOCKPICK))
                || ((p.getInventory().containsItem(Native950ThievingChance.MASTER_THIEFS_LOCKPICK, 1) || Native950Toolbelt.has(p,Native950ThievingChance.MASTER_THIEFS_LOCKPICK))
                        && Native950ThievingAssets.item(Native950ThievingChance.MASTER_THIEFS_LOCKPICK)));
    }

    public static boolean start(Player p, WorldObject o, int option) {
        Door door = door(o);
        if (p == null || !p.isNative950() || door == null || !accepts(o, option)) return false;
        if (p.getSkills().getLevel(Skills.THIEVING) < door.level) {
            p.sendMessage("You need Thieving level " + door.level + " to pick this lock.");
            return false;
        }
        if (door.lockpickRequired && !hasLockpick(p)) {
            p.sendMessage("You need a lockpick to pick this lock.");
            return false;
        }
        return p.getActionManager().setAction(new DoorAction(o, door));
    }

    /** One attempt every three ticks until the lock opens or the player walks away. */
    public static final class DoorAction extends Action {
        private final WorldObject object;
        private final Door door;
        private final IntUnaryOperator rolls;
        private WorldTile origin;
        private Object controller;
        private boolean resolved;
        /** Consecutive failures on this door, which is what the cell door's stacking bonus counts. */
        private int failures;

        public DoorAction(WorldObject object, Door door) {
            this(object, door, bound -> ThreadLocalRandom.current().nextInt(bound));
        }

        DoorAction(WorldObject object, Door door, IntUnaryOperator rolls) {
            this.object = object; this.door = door; this.rolls = rolls;
        }

        @Override public boolean start(Player p) {
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingAssets.pin("sequence", PICK_ANIMATION)) return false;
            if ("YANILLE_AGILITY_DUNGEON_DOOR".equals(door.key)) Native950AchievementEvents.mark(p,505,0);
            p.setNextFaceWorldTile(object);
            p.setNextAnimation(new Animation(PICK_ANIMATION));
            p.sendMessage("You attempt to pick the lock.");
            setActionDelay(p, 2);
            return true;
        }

        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller)
                    || Native950Thieving.underCombat(p) || door(object) != door
                    || !Native950Woodcutting.current(object) || !Native950Mining.inReach(p, object)) return false;
            if (p.getSkills().getLevel(Skills.THIEVING) < door.level) return false;
            if (door.lockpickRequired && !hasLockpick(p)) return false;
            return true;
        }

        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int level = p.getSkills().getLevel(Skills.THIEVING);
            // Wiki "Thieving" #Boost types and stacking: the boosts are additive to each other and are
            // then applied as a single multiplier to the interpolated skilling-success value.
            double bonus = Native950Thieving.equipmentBonus(p, false);
            boolean lockpick = hasLockpick(p);
            // Wiki: the doors that carry a trap take two successive rolls, the trap one first and
            // with no level requirement. A sprung trap only costs life points; the lock roll follows.
            if (door.trapPercent > 0 && rolls.applyAsInt(10000) >= door.trapDisarmChance(level, bonus)) {
                int damage = Math.min(door.trapDamage(p.getMaxHitpoints()), Math.max(0, p.getHitpoints() - 1));
                if (damage > 0) {
                    // Native life points/display are owned here, as in Native950Thieving's stun.
                    p.setHitpoints(p.getHitpoints() - damage);
                    p.getNextHits().add(new Hit(p, damage, Hit.HitLook.MELEE_DAMAGE, 0));
                    p.addHitBars();
                    p.refreshHitPoints();
                }
                p.sendMessage("You trigger a trap on the lock.");
            }
            int chance = door.chance(level, failures, lockpick, bonus);
            if (rolls.applyAsInt(10000) >= chance) {
                if (failures < Integer.MAX_VALUE) failures++;
                if (door.failXp > 0) Native950Thieving.addXp(p, door.failXp);
                p.sendMessage("You fail to pick the lock.");
                p.setNextAnimation(new Animation(PICK_ANIMATION));
                return 2;
            }
            resolved = true;
            Native950Thieving.addXp(p, door.xp);
            p.sendMessage("You pick the lock.");
            com.rs.network.packet.impl.ObjectHandler.handleDoor(p, object, OPEN_MILLIS);
            return -1;
        }

        @Override public void stop(Player p) {
            if (!resolved) p.setNextAnimation(new Animation(-1));
            setActionDelay(p, 3);
        }
    }
}
