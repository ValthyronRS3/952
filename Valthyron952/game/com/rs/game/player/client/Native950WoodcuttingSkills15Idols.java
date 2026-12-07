package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * SKILLS15 woodcutting: overgrown idols (RS3 wiki "Overgrown idol", "Light/Medium/Dense jungle vines" and the five "Overgrown
 * idol ..." buff pages, fetched 4 Oct 2026). Karamja (111302-111308) and Anachronia (114098-114103) groups in the 950.1 map.
 * <ul>
 *   <li>"Light jungle vines have 5 hardness, requiring 5 successful chops to be cleared. A medium vine has 10, a dense vine has
 *       15, and the idol has 25"; every vine and the idol need 81 and give 315 XP per successful cut.</li>
 *   <li>"All eight sets of medium and dense vines around it in the inner ring must be chopped before being able to chop the
 *       idol."</li>
 *   <li>Clearing the idol grants one of five buffs to "any players that made at least one successful cutting action": 15
 *       minutes with "at least four successful cutting actions and attempted to cut the idol itself", else 5 minutes. The
 *       idol "remains cleared for about 2 minutes and 24 seconds before the vines grow back".</li>
 *   <li>Buffs (Infobox Buff ids 40032-40036): cut rate doubled (2-tick attempts), +10% success (high-chance x1.1, as the
 *       Woodcutting "Buffs" table lists it), 10% additional log or cut ("Your Karamjan idol boost allows you to cut an extra
 *       time!"), +5% base XP, logs sent to the bank.</li>
 * </ul>
 * APPROX (wiki silent): vine success uses the idol's TreeData chance 4 ("additional (unknown) serverside scripting which alters
 * the difficulty of the tiers of vines"); an uncleared group resets 5 minutes after its first vine fell ("If the idol is left
 * too long, the vines will reset"); the buff counts down in wall-clock time and is not saved.
 */
public final class Native950WoodcuttingSkills15Idols {
    private Native950WoodcuttingSkills15Idols() { }

    static final int[] IDOLS = {111307, 114102}, CLEARED = {111308, 114103};
    static final int CLEARED_TICKS = 240, STALE_TICKS = 500;
    public static final int CUT_RATE = 40032, SUCCESS_RATE = 40033, ADDITIONAL_LOG = 40034, XP_BOOST = 40035, LOG_BANKING = 40036;
    static final int[] BUFFS = {CUT_RATE, SUCCESS_RATE, ADDITIONAL_LOG, XP_BOOST, LOG_BANKING};
    static LongSupplier wallClock = System::currentTimeMillis;

    static final class Group {
        final WorldObject idol;
        final Map<String, Integer> hits = new LinkedHashMap<>();
        final List<WorldObject> removed = new ArrayList<>();
        final Map<Player, int[]> players = new java.util.IdentityHashMap<>();
        WorldObject clearedForm;
        boolean staleScheduled;
        Group(WorldObject idol) { this.idol = idol; }
    }
    private static final Map<String, Group> GROUPS = new LinkedHashMap<>();
    private static final String BUFF = "native950.woodcutting.skills15.idolBuff";

    static String key(WorldTile t) { return t.getPlane() + ":" + t.getX() + ":" + t.getY(); }
    static boolean isIdolId(int id) { return id == IDOLS[0] || id == IDOLS[1]; }

    /** The idol whose 5x5 group this vine/idol belongs to (the idol stands in the middle of its ring). */
    static synchronized Group group(WorldObject o) {
        for (Group g : GROUPS.values())
            if (g.idol.getPlane() == o.getPlane() && Math.abs(g.idol.getX() - o.getX()) <= 2 && Math.abs(g.idol.getY() - o.getY()) <= 2) return g;
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
            WorldObject at = World.getObjectWithType(new WorldTile(o.getX() + dx, o.getY() + dy, o.getPlane()), 10);
            if (at != null && isIdolId(at.getId())) { Group g = new Group(at); GROUPS.put(key(at), g); return g; }
        }
        return null;
    }

    static int hardness(Native950WoodcuttingTables.Family f) {
        for (int h : new int[]{5, 10, 15, 25}) if (f.is("vine" + h)) return h;
        return 0;
    }

    /** "All eight sets of medium and dense vines around it in the inner ring must be chopped". */
    public static boolean idolOpen(Player p, WorldObject idol) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            WorldObject at = World.getObjectWithType(new WorldTile(idol.getX() + dx, idol.getY() + dy, idol.getPlane()), 10);
            if (at != null && Native950WoodcuttingTables.tree(at.getId()) != null && Native950WoodcuttingTables.tree(at.getId()).family().is("idol")) return false;
        }
        Group g = group(idol);
        if (g != null && p != null) g.players.computeIfAbsent(p, k -> new int[2])[1] = 1; // attempted the idol
        return true;
    }

    /** One successful cut on a vine or the idol; true when the object is gone (the action stops). */
    public static synchronized boolean success(Player p, WorldObject o, Native950WoodcuttingTables.Family f) {
        if (p == null || o == null || f == null || !f.is("idol")) return false;
        Group g = group(o);
        if (g == null) return false;
        g.players.computeIfAbsent(p, k -> new int[2])[0]++;
        int hits = g.hits.merge(key(o), 1, Integer::sum);
        if (hits < hardness(f)) return false;
        g.hits.remove(key(o));
        if (f.is("idolCentre")) { clear(g, o); return true; }
        World.removeObject(o);
        g.removed.add(o);
        if (!g.staleScheduled) {
            g.staleScheduled = true;
            WorldTasksManager.schedule(new WorldTask() { @Override public void run() { if (g.clearedForm == null) reset(g); stop(); } }, STALE_TICKS);
        }
        return true;
    }

    static void clear(Group g, WorldObject idol) {
        int cleared = idol.getId() == IDOLS[0] ? CLEARED[0] : CLEARED[1];
        g.clearedForm = new WorldObject(cleared, idol.getType(), idol.getRotation(), idol);
        World.spawnObject(g.clearedForm);
        for (Map.Entry<Player, int[]> e : g.players.entrySet()) {
            Player p = e.getKey();
            if (p == null || p.hasFinished() || !p.isNative950() || e.getValue()[0] < 1) continue;
            boolean full = e.getValue()[0] >= 4 && e.getValue()[1] == 1;
            grant(p, BUFFS[Native950WoodcuttingSkills15.random.applyAsInt(BUFFS.length)], full ? 15 : 5);
            if (idol.getId() == IDOLS[1]) Native950LeaguesGlobal.anachroniaIdol(p);
        }
        g.players.clear();
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { reset(g); stop(); } }, CLEARED_TICKS);
    }

    /** The vines grow back and the idol is overgrown again. */
    static synchronized void reset(Group g) {
        for (WorldObject vine : g.removed) if (World.getObjectWithType(vine, vine.getType()) == null) World.spawnObject(vine);
        g.removed.clear(); g.hits.clear(); g.staleScheduled = false;
        if (g.clearedForm != null) {
            if (World.getObjectWithType(g.clearedForm, g.clearedForm.getType()) == g.clearedForm) World.spawnObject(g.idol);
            g.clearedForm = null;
        }
    }

    // ------------------------------------------------------------------ the five buffs

    static void grant(Player p, int buff, int minutes) {
        p.getTemporaryAttributtes().put(BUFF, new long[]{buff, wallClock.getAsLong() + minutes * 60_000L});
        Native950BuffBar.driveBoss(buff);
        Native950BuffBar.show(p, buff, minutes * 100);
    }

    /** The active idol buff struct, or -1. */
    public static int active(Player p) {
        if (p == null) return -1;
        Object o = p.getTemporaryAttributtes().get(BUFF);
        if (!(o instanceof long[])) return -1;
        long[] b = (long[]) o;
        if (b[1] <= wallClock.getAsLong()) { p.getTemporaryAttributtes().remove(BUFF); Native950BuffBar.clear(p, (int) b[0]); return -1; }
        return (int) b[0];
    }

    public static boolean cutRate(Player p) { return active(p) == CUT_RATE; }
    public static boolean successRate(Player p) { return active(p) == SUCCESS_RATE; }
    public static boolean xpBoost(Player p) { return active(p) == XP_BOOST; }
    public static boolean banking(Player p) { return active(p) == LOG_BANKING; }

    /** "A 10% chance to gain an additional log or cut an additional time." */
    public static boolean additional(Player p) {
        if (active(p) != ADDITIONAL_LOG || Native950WoodcuttingSkills15.random.applyAsInt(10) != 0) return false;
        p.sendMessage("Your Karamjan idol boost allows you to cut an extra time!", true);
        return true;
    }

    /** "Any logs chopped will be sent directly to your bank": the logs just received move to the bank when it has room. */
    public static void bankLogs(Player p, int log, int amount) {
        if (amount < 1 || !banking(p) || p.getBank() == null) return;
        int held = p.getInventory().items.getNumberOf(log), n = Math.min(held, amount);
        if (n < 1 || !p.getBank().hasBankSpace() && p.getBank().getItem(log) == null) return;
        if (!Native950Skilling.consumeItem(p, log, n)) return;
        p.getBank().addItem(new com.rs.game.item.Item(log, n), false);
    }

    /** Test seam. */
    static synchronized void forget() { GROUPS.clear(); }
}
