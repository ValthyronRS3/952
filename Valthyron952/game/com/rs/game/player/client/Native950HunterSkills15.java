package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS15 hunter (4 Oct 2026): one entry point for the content this pass adds, so the shared router keeps calling the
 * existing Hunter hooks ({@link Native950HunterSkills11}, {@link Native950HunterMarkShop}) and only the world populator needs
 * one marked line.
 * <ul>
 *   <li>{@link Native950HunterSkills15PuroPuro} - Puro-Puro / Impetuous Impulses (crop circle, portal, magical wheat,
 *       Elnock Inquisitor, the maze implings, imp defenders).</li>
 *   <li>{@link Native950HunterSkills15Penguins} - the Penguin Hunter area (Iceberg boats, ice-floe stepping stones,
 *       Jim and the Kgp agent hand-in, the penguins themselves).</li>
 *   <li>{@link Native950HunterSkills15Traps} - trap trigger locs and the yellow salamander's loot.</li>
 * </ul>
 * Feature-state tag {@link #TAG} (SKILLS15 hunter range 370-374): version, flags (Elnock met, Elnock's spare equipment
 * claimed, Jim's briefing heard).
 */
public final class Native950HunterSkills15 {
    static final int TAG = 370, VERSION = 1;
    static final int FLAG_ELNOCK_MET = 1, FLAG_SPARE_CLAIMED = 2, FLAG_JIM_BRIEFED = 4;
    private Native950HunterSkills15() { }

    // ------------------------------------------------------------------ saved flags (tag 370)

    static int flags(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(TAG);
        if (b == null || b.length != 2 || b[0] != VERSION || (b[1] & ~7) != 0) return 0; // a malformed field reads as fresh
        return b[1];
    }
    static boolean flag(Player p, int flag) { return (flags(p) & flag) != 0; }
    static void setFlag(Player p, int flag) {
        int next = flags(p) | flag;
        Native950FeatureState.put(p, TAG, new byte[]{VERSION, (byte) next});
    }

    // ------------------------------------------------------------------ authored population

    /** {npcId, x, y, plane, wander}. Grades and sources: see each module. */
    static final List<int[]> ROWS;
    static {
        List<int[]> rows = new ArrayList<>();
        rows.addAll(Native950HunterSkills15Penguins.rows());
        rows.addAll(Native950HunterSkills15PuroPuro.rows());
        // Yellow salamander (wiki "Yellow salamander", NPC 26576, "Southern Hunter Area on Anachronia", net trap on a young
        // tree). APPROX placement: the wiki pins (3949-3975, 4074-4088) are in a map frame that does not match the 2721
        // scene, so the eleven salamanders stand on free tiles around the area's six Young tree [Set-trap] 114091 locs
        // (5489,2164 5495,2153 5496,2164 5500,2167 5505,2160 5507,2167 - whole-map loc scan).
        int[][] yellow = {{5490, 2162}, {5495, 2155}, {5497, 2162}, {5500, 2165}, {5504, 2161}, {5507, 2165},
                {5486, 2163}, {5493, 2161}, {5499, 2161}, {5502, 2163}, {5509, 2163}};
        for (int[] t : yellow) rows.add(new int[]{Native950HunterSkills15Traps.YELLOW_SALAMANDER, t[0], t[1], 0, 3});
        // Plover birds (wiki "Plover bird" NPC map, 16 pins south of Sophanem, NPC 24493). APPROX (wiki silent): wander 3.
        int[][] plover = {{3275, 2682}, {3278, 2685}, {3279, 2675}, {3279, 2682}, {3279, 2685}, {3281, 2677}, {3281, 2680}, {3284, 2670},
                {3284, 2676}, {3285, 2664}, {3286, 2674}, {3287, 2670}, {3289, 2666}, {3289, 2668}, {3291, 2664}, {3292, 2662}};
        for (int[] t : plover) rows.add(new int[]{24493, t[0], t[1], 0, 3});
        ROWS = Collections.unmodifiableList(rows);
    }

    /** World populator (Native950World.drainSpawnRegions, one marked line): this region's rows, placed once. */
    public static int populateRegion(int regionId) {
        int placed = 0;
        for (int[] r : ROWS) {
            WorldTile t = new WorldTile(r[1], r[2], r[3]);
            if (t.getRegionId() != regionId || !pinned(r[0])) continue;
            if (standing(r[0], t)) continue; // a data spawn (spawns.json) already placed this identity here
            if (place(r[0], t, r[4]) != null) placed++;
        }
        placed += Native950HunterSkills15PuroPuro.populateRegion(regionId);
        return placed;
    }

    static boolean pinned(int npcId) {
        return Native950HunterAssets.verified("npc", npcId) || Native950Implings.pin("npc", npcId);
    }

    /** An NPC of this id already placed on this row's tile (a data spawn of the same identity, or this row placed before). */
    static boolean standing(int npcId, WorldTile t) {
        for (NPC n : Native950World.getInstance().nativeNpcs())
            if (n != null && n.getId() == npcId && !n.hasFinished() && n.getRespawnTile() != null && n.getRespawnTile().matches(t)) return true;
        return false;
    }

    static NPC place(int npcId, WorldTile t, int wander) {
        try {
            World.getRegion(t.getRegionId(), true);
            if (!Native950World.getInstance().hasAuthoredNpcCapacity()) return null;
            NPC n = NPC.createNative950Diagnostic(npcId, t);
            Native950World.getInstance().addAuthoredNpc(n, null, wander);
            return n;
        } catch (RuntimeException refused) { return null; }
    }

    static void remove(NPC n) {
        if (n == null) return;
        Native950World.getInstance().removeAuthoredNpc(n);
        World.removeNative950Npc(n);
    }

    // ------------------------------------------------------------------ routing (called from the existing Hunter hooks)

    public static boolean handlesObject(WorldObject object, int option) {
        return Native950HunterSkills15PuroPuro.handlesObject(object, option) || Native950HunterSkills15Penguins.handlesObject(object, option)
                || Native950HunterSkills15PenguinTracking.handles(object, option);
    }
    public static boolean interactObject(Player p, WorldObject object, int option) {
        if (Native950HunterSkills15PuroPuro.handlesObject(object, option)) return Native950HunterSkills15PuroPuro.object(p, object, option);
        if (Native950HunterSkills15Penguins.handlesObject(object, option)) return Native950HunterSkills15Penguins.object(p, object, option);
        if (Native950HunterSkills15PenguinTracking.handles(object, option)) return Native950HunterSkills15PenguinTracking.interact(p, object, option);
        return false;
    }
    public static boolean handlesNpc(NPC npc, int option) {
        return Native950HunterSkills15PuroPuro.handlesNpc(npc, option) || Native950HunterSkills15Penguins.handlesNpc(npc, option);
    }
    public static boolean npc(Player p, NPC npc, int option) {
        if (Native950HunterSkills15PuroPuro.handlesNpc(npc, option)) return Native950HunterSkills15PuroPuro.npc(p, npc, option);
        if (Native950HunterSkills15Penguins.handlesNpc(npc, option)) return Native950HunterSkills15Penguins.npc(p, npc, option);
        return false;
    }
    /** Interface actions (chained from Native950HunterMarkShop.handle, which the router calls for every button). */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) { return Native950HunterSkills15PuroPuro.handle(p, a); }
    /** Per-player tick (chained from Native950HunterMarkShop.tick). */
    public static void tick(Player p) { Native950HunterSkills15PuroPuro.tick(p); }
    /** Close-modal (chained from Native950HunterMarkShop.closeModal). */
    public static boolean closeModal(Player p) { return Native950HunterSkills15PuroPuro.closeModal(p); }
    /**
     * Region music the 910 regional list lacks (Native950RegionMusicCatalog, one marked line): wiki "Puro-Puro" ==Music==
     * "Impetuous" (Impetuous Impulses infobox music = Impetuous) for the nine map squares of the maze (2496-2687, 4224-4415),
     * and wiki "Penguin Hunter area" ==Music== "Ice Day for Penguins" for its map square 10814 (2688-2751, 3968-4031).
     * Both names are cache music tracks (enum 1345; music-ui-950.tsv rows 474 / 665).
     */
    public static String areaMusic(int regionId) {
        int rx = regionId >> 8, ry = regionId & 255;
        if (rx >= 39 && rx <= 41 && ry >= 66 && ry <= 68) return "Impetuous";
        if (regionId == 10814) return "Ice Day for Penguins";
        return null;
    }
    /** Spawn admission for the router's catchable-NPC census: the Puro-Puro maze implings are catch targets. */
    public static boolean populationCandidate(int npcId) { return false; }
}
