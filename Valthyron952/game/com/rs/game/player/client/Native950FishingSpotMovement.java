package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS15 fishing: ordinary fishing spots move. Fishing spot: "Fishing spots will move to a nearby game square after a
 * random period of time, which according to timing ten movements happens on average every 4 minutes and 12 seconds."
 * Every placed table spot (the 910 roster and this skill's wiki rows) gets a clock; when it runs out the spot steps to
 * another fishable water square near its spawn tile and anyone fishing it stops (the journey's tile check), as in RS3.
 *
 * <p>APPROX (wiki silent on the spread and the distance): 320-520 ticks (mean 420 = 4 min 12 s) and squares within 2 of the
 * spawn tile whose footprint is water beside a standable tile and that no other spot holds. The ghostly sole spot stays
 * ("ghostly sole spots do not deplete and respawn in different locations"); the Deep Sea Fishing hub moves its own spots.
 */
final class Native950FishingSpotMovement {
    private Native950FishingSpotMovement() { }

    static final int RADIUS = 2, SCAN_EVERY = 100;
    private static final Map<NPC, int[]> CLOCKS = new IdentityHashMap<>(); // npc -> {ticks left, home x, home y}
    private static long tick;

    static boolean moves(NPC npc) {
        return npc != null && npc.isNative950() && !npc.hasFinished() && Native950FishingTables.spotCandidate(npc.getId())
                && npc.getId() != Native950FishingSkills15.GHOSTLY_SOLE_SPOT && !Native950FishingDeepSea.inHub(npc);
    }

    static synchronized void worldTick() {
        if (++tick % SCAN_EVERY == 1) discover();
        List<NPC> due = new ArrayList<>();
        for (Map.Entry<NPC, int[]> e : CLOCKS.entrySet()) {
            NPC npc = e.getKey();
            if (npc.hasFinished() || World.getNPCs().get(npc.getIndex()) != npc) { e.getValue()[0] = -1; continue; }
            if (--e.getValue()[0] <= 0) due.add(npc);
        }
        CLOCKS.values().removeIf(v -> v[0] < 0);
        for (NPC npc : due) move(npc);
    }

    static synchronized void discover() {
        for (NPC npc : World.getNPCs()) if (moves(npc) && !CLOCKS.containsKey(npc))
            CLOCKS.put(npc, new int[]{Native950FishingDeepSea.moveTimer(), npc.getX(), npc.getY()});
    }

    static synchronized int tracked() { return CLOCKS.size(); }
    static synchronized int[] clock(NPC npc) { return CLOCKS.get(npc); }

    /** Steps the spot to another nearby fishable square (the clock restarts even when there is none). */
    static synchronized boolean move(NPC npc) {
        int[] c = CLOCKS.get(npc);
        if (c == null) return false;
        c[0] = Native950FishingDeepSea.moveTimer();
        WorldTile to = destination(npc, c[1], c[2]);
        if (to == null) return false;
        npc.enableNative950Movement();
        npc.setNextWorldTile(to);
        return true;
    }

    static WorldTile destination(NPC npc, int homeX, int homeY) {
        int size = Math.max(1, npc.getSize());
        List<WorldTile> options = new ArrayList<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) for (int dy = -RADIUS; dy <= RADIUS; dy++) {
            WorldTile t = new WorldTile(homeX + dx, homeY + dy, npc.getPlane());
            if (t.getX() == npc.getX() && t.getY() == npc.getY() || !Native950FishingDeepSea.fishable(t, size) || held(t, npc)) continue;
            options.add(t);
        }
        return options.isEmpty() ? null : options.get((int) Math.min(options.size() - 1, Math.floor(Native950FishingDeepSea.roll() * options.size())));
    }

    /** Another tracked spot stands on or next to the square. */
    static boolean held(WorldTile t, NPC self) {
        for (NPC o : CLOCKS.keySet()) if (o != self && !o.hasFinished() && o.getPlane() == t.getPlane()
                && Math.abs(o.getX() - t.getX()) <= 1 && Math.abs(o.getY() - t.getY()) <= 1) return true;
        return false;
    }

    static synchronized void worldCleared() { CLOCKS.clear(); }
}
