package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Harry-only {@code ::nextstep}: teleport to the current {@link Native950QuestGuide} objective for the
 * single quest in progress. Reuses each module's helper target so new quests need no extra wiring beyond
 * {@link Native950QuestModule#refreshHelper}.
 */
final class Native950QuestNextStep {
    private Native950QuestNextStep() { }

    static String run(Player p) {
        if (p == null) return "No player.";
        List<Integer> active = inProgress(p);
        if (active.isEmpty())
            return "No quest in progress. Start one first (only keep one active for ::nextstep).";
        if (active.size() > 1) {
            StringBuilder names = new StringBuilder();
            for (int key : active) {
                if (names.length() > 0) names.append(", ");
                names.append(Native950QuestDevCommand.name(key)).append(" (").append(key).append(')');
            }
            return "Multiple quests in progress: " + names + ". Finish or reset extras so only one is active.";
        }
        int key = active.get(0);
        String name = Native950QuestDevCommand.name(key);
        Object impl = Native950QuestRegistry.implementation(key);
        if (!(impl instanceof Native950QuestModule))
            return name + " is not a quest module; cannot resolve a helper target.";
        Native950QuestModule module = (Native950QuestModule) impl;
        module.refreshHelper(p);
        Native950QuestGuide.Target target = Native950QuestGuide.currentTarget(p);
        if (target == null)
            return name + " has no quest-helper target for the current step.";
        WorldTile dest = Native950QuestGuide.stepTile(p, target);
        if (dest == null)
            return name + " helper target has no tile to teleport to.";
        WorldTile free = freeNear(dest, p.getSize());
        if (free == null)
            return "The next step of " + name + " is blocked in this cache (" + dest.getX() + "," + dest.getY() + "," + dest.getPlane() + ").";
        Native950LeagueGates.passTeleport(p);
        p.resetWalkSteps();
        p.setRouteEvent(null);
        p.setNextForceMovement(null);
        p.setNextWorldTile(free);
        Native950LeagueGates.clearTeleport(p);
        String tip = target.tip == null || target.tip.isEmpty() ? "current objective" : target.tip;
        return "Next step - " + name + ": " + tip + " @ " + free.getX() + "," + free.getY() + "," + free.getPlane();
    }

    private static List<Integer> inProgress(Player p) {
        List<Integer> out = new ArrayList<>();
        for (int key : Native950QuestRegistry.implementedKeys()) {
            if (Native950QuestRegistry.status(p, key) == 1) out.add(key);
        }
        return out;
    }

    private static WorldTile freeNear(WorldTile tile, int size) {
        for (int r = 0; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    WorldTile t = new WorldTile(tile.getX() + dx, tile.getY() + dy, tile.getPlane());
                    for (int rx = t.getX() >> 6; rx <= (t.getX() + size - 1) >> 6; rx++)
                        for (int ry = t.getY() >> 6; ry <= (t.getY() + size - 1) >> 6; ry++)
                            World.getRegion((rx << 8) | ry, true);
                    if (World.canMoveNPC(t, size)) return t;
                }
            }
        }
        return null;
    }
}
