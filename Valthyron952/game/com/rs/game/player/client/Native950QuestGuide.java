package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.function.Function;

/**
 * Quest-helper guidance for the native 950 client: one yellow {@code HINT_ARROW} locked onto the
 * objective NPC (or their tile when far / unloaded). Re-aims every few ticks so the arrow snaps
 * onto the live entity once they enter view.
 *
 * <p>Retail cyan outline boxes are a Quest Helper <em>client plugin</em> overlay - not available via
 * server packets on OpenNXT. Only a single arrow is drawn; {@link Target#area} is kept as a no-op so
 * callers can document intended rooms without spawning extra arrows.
 */
public final class Native950QuestGuide {
    private static final String ATTR_KEY = "native950-quest-guide-key";
    private static final String ATTR_TARGET = "native950-quest-guide-target";
    private static final String ATTR_TASK = "native950-quest-guide-task";
    /** Re-aim cadence (game ticks ~ 600ms). */
    private static final int REAIM_TICKS = 3;
    /** Prefer binding the arrow to a live NPC once within this Chebyshev distance. */
    private static final int NPC_LOCK_RANGE = 48;

    private Native950QuestGuide() { }

    /** One active helper target: prefer any live NPC from {@code npcIds}, else {@code tile}. */
    public static final class Target {
        final int[] npcIds;
        final WorldTile tile;
        final String tip;
        final int objectId;

        Target(int[] npcIds, WorldTile tile, int objectId, String tip) {
            this.npcIds = npcIds == null ? new int[0] : npcIds.clone();
            this.tile = tile;
            this.objectId = objectId;
            this.tip = tip == null ? "" : tip;
        }

        public static Target npc(WorldTile spawn, String tip, int... npcIds) {
            return new Target(npcIds, spawn, -1, tip);
        }

        public static Target object(WorldTile at, int objectId, String tip) {
            return new Target(null, at, objectId, tip);
        }

        public static Target tile(WorldTile at, String tip) {
            return new Target(null, at, -1, tip);
        }

        /**
         * Document-only: retail would outline this room. The server cannot draw that overlay, so this
         * returns {@code this} unchanged (never spawns extra arrows).
         */
        public Target area(WorldTile sw, int width, int height) { return this; }
    }

    /** Claim ownership and start (or replace) the re-aim loop for {@code questKey}. */
    public static void aim(Player p, int questKey, Target target) {
        if (p == null || target == null) return;
        claim(p, questKey);
        p.getTemporaryAttributtes().put(ATTR_TARGET, target);
        aimOnce(p, target);
        ensureLoop(p, questKey);
    }

    public static void point(Player p, WorldTile tile) {
        if (p == null || tile == null) return;
        Native950QuestPresentation.hintArrow(p, tile);
    }

    /** @deprecated prefer {@link #aim}; kept for one-shot callers. */
    @Deprecated
    public static void pointNpcOrTile(Player p, int npcId, WorldTile tile) {
        aim(p, ownedKey(p), Target.npc(tile, null, npcId));
    }

    /** True when this player's active helper (if any) belongs to {@code questKey}. */
    public static boolean owns(Player p, int questKey) {
        if (p == null) return false;
        Object k = p.getTemporaryAttributtes().get(ATTR_KEY);
        return k instanceof Integer && ((Integer) k).intValue() == questKey;
    }

    /** Clears only when this quest currently owns the helper arrow. */
    public static void clearIfOwned(Player p, int questKey) {
        if (owns(p, questKey)) clear(p);
    }

    public static void clear(Player p) {
        if (p == null) return;
        stopLoop(p);
        // Clear any leftover rockertunity-style beacon from earlier helper builds.
        Object prev = p.getTemporaryAttributtes().remove("native950-quest-guide-spot");
        if (prev instanceof WorldTile)
            Native950ZoneEffects.tileGraphicAnyPlane(p, (WorldTile) prev, -1, 0, 0);
        // Wipe all slots so leftover corner markers from the old area helper disappear.
        Native950QuestPresentation.clearAllHintArrows(p);
        p.getTemporaryAttributtes().remove(ATTR_KEY);
        p.getTemporaryAttributtes().remove(ATTR_TARGET);
        p.getTemporaryAttributtes().remove("native950-quest-guide-tip");
    }

    public static void claim(Player p, int questKey) {
        if (p == null) return;
        Object prev = p.getTemporaryAttributtes().get(ATTR_KEY);
        if (prev instanceof Integer && ((Integer) prev).intValue() != questKey) clear(p);
        p.getTemporaryAttributtes().put(ATTR_KEY, Integer.valueOf(questKey));
    }

    private static int ownedKey(Player p) {
        Object k = p.getTemporaryAttributtes().get(ATTR_KEY);
        return k instanceof Integer ? ((Integer) k).intValue() : -1;
    }

    private static void ensureLoop(Player p, int questKey) {
        if (p.getTemporaryAttributtes().get(ATTR_TASK) != null) return;
        final Object token = new Object();
        p.getTemporaryAttributtes().put(ATTR_TASK, token);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (p.hasFinished() || p.getTemporaryAttributtes().get(ATTR_TASK) != token) { stop(); return; }
                Object key = p.getTemporaryAttributtes().get(ATTR_KEY);
                if (!(key instanceof Integer) || ((Integer) key).intValue() != questKey) {
                    stopLoop(p); stop(); return;
                }
                Object t = p.getTemporaryAttributtes().get(ATTR_TARGET);
                if (!(t instanceof Target)) { stopLoop(p); stop(); return; }
                aimOnce(p, (Target) t);
            }
        }, REAIM_TICKS, REAIM_TICKS);
    }

    private static void stopLoop(Player p) {
        p.getTemporaryAttributtes().remove(ATTR_TASK);
    }

    private static void aimOnce(Player p, Target target) {
        NPC npc = findBest(p, target.npcIds);
        if (npc != null && within(p, npc, NPC_LOCK_RANGE)) {
            Native950QuestPresentation.hintArrow(p, npc);
            return;
        }
        WorldTile tile = target.tile;
        if (target.objectId > 0) {
            WorldObject obj = findObject(p, target.objectId, tile, 64);
            if (obj != null) {
                Native950QuestPresentation.hintArrow(p, new WorldTile(obj.getX(), obj.getY(), obj.getPlane()));
                return;
            }
        }
        if (tile != null) Native950QuestPresentation.hintArrow(p, tile);
        else if (npc != null) Native950QuestPresentation.hintArrow(p, npc);
    }

    private static boolean within(Player p, NPC n, int range) {
        if (p.getPlane() != n.getPlane()) return false;
        return Math.max(Math.abs(n.getX() - p.getX()), Math.abs(n.getY() - p.getY())) <= range;
    }

    /** Closest matching NPC anywhere in the world (plane-agnostic prefer same plane). */
    private static NPC findBest(Player p, int[] ids) {
        if (p == null || ids == null || ids.length == 0) return null;
        NPC best = null; int bestDist = Integer.MAX_VALUE;
        for (NPC n : com.rs.game.World.getNPCs()) {
            if (n == null || n.hasFinished() || n.isDead()) continue;
            boolean match = false;
            for (int id : ids) if (n.getId() == id) { match = true; break; }
            if (!match) continue;
            int planePenalty = n.getPlane() == p.getPlane() ? 0 : 100000;
            int d = planePenalty + Math.max(Math.abs(n.getX() - p.getX()), Math.abs(n.getY() - p.getY()));
            if (d < bestDist) { best = n; bestDist = d; }
        }
        return best;
    }

    private static WorldObject findObject(Player p, int id, WorldTile near, int range) {
        if (near == null) near = p;
        WorldObject exact = com.rs.game.World.getObjectWithId(near, id);
        if (exact != null) return exact;
        int r = Math.min(range, 8);
        WorldObject best = null; int bestDist = Integer.MAX_VALUE;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                if (dx == 0 && dy == 0) continue;
                WorldTile t = new WorldTile(near.getX() + dx, near.getY() + dy, near.getPlane());
                WorldObject o = com.rs.game.World.getObjectWithId(t, id);
                if (o == null) continue;
                int d = Math.max(Math.abs(t.getX() - p.getX()), Math.abs(t.getY() - p.getY()));
                if (d < bestDist) { best = o; bestDist = d; }
            }
        }
        return best;
    }

    /** Optional tip line once when the target tip changes. */
    public static void tip(Player p, String message) {
        if (p == null || message == null || message.isEmpty()) return;
        Object last = p.getTemporaryAttributtes().get("native950-quest-guide-tip");
        if (message.equals(last)) return;
        p.getTemporaryAttributtes().put("native950-quest-guide-tip", message);
        p.sendMessage("<col=ffcc33>Quest helper:</col> " + message);
    }

    /** Build a target from a stage resolver for quest modules. */
    public static void aimResolved(Player p, int questKey, Function<Player, Target> resolve) {
        if (p == null || resolve == null) return;
        Target t = resolve.apply(p);
        if (t == null) { clear(p); return; }
        aim(p, questKey, t);
        tip(p, t.tip);
    }

    /** The quest key currently owning the helper arrow, or {@code null}. */
    public static Integer ownedQuestKey(Player p) {
        if (p == null) return null;
        Object k = p.getTemporaryAttributtes().get(ATTR_KEY);
        return k instanceof Integer ? (Integer) k : null;
    }

    /** The active helper target, or {@code null} when none is aimed. */
    public static Target currentTarget(Player p) {
        if (p == null) return null;
        Object t = p.getTemporaryAttributtes().get(ATTR_TARGET);
        return t instanceof Target ? (Target) t : null;
    }

    /**
     * Best teleport tile for a helper target: live NPC if loaded, else the object instance near the
     * pinned tile, else the pinned tile itself.
     */
    public static WorldTile stepTile(Player p, Target target) {
        if (target == null) return null;
        NPC npc = findBest(p, target.npcIds);
        if (npc != null) return new WorldTile(npc.getX(), npc.getY(), npc.getPlane());
        if (target.objectId > 0 && target.tile != null) {
            WorldObject obj = findObject(p, target.objectId, target.tile, 64);
            if (obj != null) return new WorldTile(obj.getX(), obj.getY(), obj.getPlane());
        }
        return target.tile == null ? null : new WorldTile(target.tile);
    }
}
