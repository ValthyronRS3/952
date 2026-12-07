package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Portable brazier (wiki: <i>Portable brazier</i>, <i>Pay-to-play Firemaking training</i>, <i>Brooch of the Gods</i>).
 *
 * <ul>
 *   <li>Item 35228 "Deploy" places scenery 106601 ("Add logs", "Add bones", "Configure") "one space in front of
 *       where the player is currently standing"; it lasts 5 minutes, and "Extend existing" adds 5 minutes "up to a
 *       soft cap of 60 minutes per portable station".</li>
 *   <li>Logs added to it: "a 10% base Firemaking experience boost", "counts as always having the maximum number of
 *       people burning a bonfire on it" (+4 %) - 14.4 % over a lone bonfire; "a chance of 10% that the log will be
 *       saved while still granting full experience", doubled by a worn Brooch of the Gods; "one log every 3.6
 *       seconds (same as with bonfires)"; a life-point boost "upon adding one log ... 66 minutes regardless of the
 *       type of logs used", refreshed by every log; fire spirits emerge as on a bonfire.</li>
 * </ul>
 *
 * Stated local approximations: "Extend existing" extends the nearest live brazier within
 * {@value #EXTEND_RANGE} tiles (the wiki does not give a range); "Add bones" (Cremation, a Halloween-event unlock
 * that is not native) and "Configure" are not routed; the brazier is a world object anyone may use.
 */
public final class Native950PortableBrazier {
    public static final int ITEM = 35228, OBJECT = 106601, OBJECT_BONES_FIRST = 106602;
    public static final int LIFETIME_TICKS = 500, MAX_TICKS = 6000, EXTEND_RANGE = 16;
    public static final double EXPERIENCE_BONUS = 0.10;
    public static final int SAVE_PERCENT = 10, BOOST_MINUTES = 66;
    private static final Map<WorldObject, int[]> LIVE = new LinkedHashMap<WorldObject, int[]>();

    private Native950PortableBrazier() { }

    /** Item and scenery identities are pinned in this skill's fourth-pass file. */
    public static boolean available() {
        return Native950FiremakingCatalog.pinned("item", ITEM) && Native950FiremakingCatalog.pinned("object", OBJECT);
    }

    /** A live, deployed brazier (either cached option order). */
    public static boolean isBrazier(WorldObject object) {
        if (object == null || (object.getId() != OBJECT && object.getId() != OBJECT_BONES_FIRST)) return false;
        return Native950FiremakingCatalog.pinned("object", object.getId())
                && World.getObjectWithType(object, object.getType()) == object;
    }

    /** 1-based index of the cached "Add logs" option, or 0. */
    public static int addLogsOption(WorldObject object) {
        if (!isBrazier(object)) return 0;
        String[] options = object.getDefinitions().options;
        for (int i = 0; options != null && i < options.length; i++) if ("Add logs".equalsIgnoreCase(options[i])) return i + 1;
        return 0;
    }

    /** Ticks this brazier has left, or -1 when it is not one of ours. */
    public static int remaining(WorldObject object) {
        int[] left = LIVE.get(object);
        return left == null ? -1 : left[0];
    }

    public static boolean deploy(Player p) {
        if (p == null || !available()) return false;
        if (!p.getInventory().containsItem(ITEM, 1)) return true;
        WorldTile tile = inFront(p);
        if (tile == null || !World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1)
                || World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOT_FLOOR) != null) {
            p.getPackets().sendGameMessage("You can't deploy a portable brazier here.");
            return true;
        }
        if (!Native950Skilling.consumeItem(p, ITEM, 1)) return true;
        final WorldObject brazier = new WorldObject(OBJECT, 10, 0, tile.getX(), tile.getY(), tile.getPlane());
        World.spawnObject(brazier);
        final int[] left = {LIFETIME_TICKS};
        LIVE.put(brazier, left);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (--left[0] > 0 && World.getObjectWithType(brazier, brazier.getType()) == brazier) return;
                LIVE.remove(brazier);
                if (World.getObjectWithType(brazier, brazier.getType()) == brazier) World.removeObject(brazier);
                stop();
            }
        }, 0, 0);
        p.getPackets().sendGameMessage("You deploy a portable brazier. It will last for 5 minutes.");
        return true;
    }

    /** Adds five minutes to the nearest live brazier, up to sixty. */
    public static boolean extend(Player p) {
        if (p == null || !available()) return false;
        if (!p.getInventory().containsItem(ITEM, 1)) return true;
        WorldObject nearest = null;
        int best = Integer.MAX_VALUE;
        for (WorldObject brazier : new ArrayList<WorldObject>(LIVE.keySet())) {
            if (brazier.getPlane() != p.getPlane() || !p.withinDistance(brazier, EXTEND_RANGE) || !isBrazier(brazier)) continue;
            int d = Math.max(Math.abs(brazier.getX() - p.getX()), Math.abs(brazier.getY() - p.getY()));
            if (d < best) { best = d; nearest = brazier; }
        }
        if (nearest == null) { p.getPackets().sendGameMessage("There is no portable brazier nearby to extend."); return true; }
        int[] left = LIVE.get(nearest);
        if (left[0] + LIFETIME_TICKS > MAX_TICKS) {
            p.getPackets().sendGameMessage("That portable brazier cannot last any longer.");
            return true;
        }
        if (!Native950Skilling.consumeItem(p, ITEM, 1)) return true;
        left[0] += LIFETIME_TICKS;
        p.getPackets().sendGameMessage("You extend the portable brazier; it will last for another " + (left[0] / 100) + " minutes.");
        return true;
    }

    /** The tile the player faces, one step away. */
    static WorldTile inFront(Player p) {
        byte[] delta;
        try { delta = Utils.getDirection(p.getDirection()); } catch (RuntimeException unknown) { delta = new byte[]{0, -1}; }
        return new WorldTile(p.getX() + delta[0], p.getY() + delta[1], p.getPlane());
    }

    /** 10 % (20 % with a Brooch of the Gods) chance the log is saved; {@code roll} is 0..99. */
    public static boolean savesLog(Player p, int roll) {
        return roll < SAVE_PERCENT * (Native950FiremakingBoosts.brooch(p) ? 2 : 1);
    }

    /** Test seam: every brazier this process deployed. */
    static List<WorldObject> live() { return new ArrayList<WorldObject>(LIVE.keySet()); }
}
