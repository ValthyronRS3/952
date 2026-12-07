package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SKILLS15 thieving: pickpocket targets of the wiki's Thieving table that the 950 world never placed - no {@code spawns.json}
 * row and no overlay table row names their pickpocketable form (the audit's "20 targets without spawns"). Each row is a
 * wiki NPC-map pin ({{NPC map}} / {{LocLine}} coordinates of the target's own page, fetched 4 Oct 2026) whose tile is
 * floor-free in the 950 map (tools/ThievingSkills15Probe950 {@code free=}); every id is the cache form that carries the
 * Pickpocket option and already sits in {@code thieving-targets-950.tsv}:
 * <ul>
 *   <li><b>Menaphite Thug</b> 1905 - the "Menaphite Thug" page's ten Pollnivneach pins name 1903, The Feud's multiloc
 *       (varbit 9718: 1904 before the quest, 1905 "Pickpocket, Lure, Knock-Out" after); the quest is not native, so the
 *       post-quest form stands there (and the legacy 1903 rows, a variable-form spawn, never produced an NPC).</li>
 *   <li><b>Monkey knife fighter</b> 13212 - the twelve Ape Atoll pins (planes 0-2) name 13211, the Monkey Madness multiloc
 *       (varbit 9348) whose form 1 is the "Pickpocket" fighter 13212 (the page's 13192 pins are another NPC).</li>
 *   <li><b>Goebie scavenger</b> 17501 - the page's Mazcab pin (map 682, 4237,825).</li>
 *   <li><b>Trainee archaeologist</b> 17490/17491, <b>Archaeologist</b> 17496/17497, <b>Archaeology professor</b> 17505 -
 *       the pages' main-world dig-site pins (Varrock Dig Site / Exam Centre, Kharid-et, Everlight, Stormguard Citadel plane 1);
 *       the pins do not say which of the two appearances stands where (APPROX: alternated). The Stormguard trainee pin
 *       (3429,3698) and the "Depths" professor pin (2220,9265) are not floor in the 950 map and are left out.</li>
 * </ul>
 * Not placed (no usable pin): Cyclops (Cyclosis) - its four pins are not floor in the 950 map; Cave goblin (Dorgesh-Kaan) -
 * map-local pins only; Ranger, Wizards' Tower mage/master mage, Rogue Enforcer/Captain (the one pin names the ground-floor
 * Rogue multiloc), Menaphos market guard, TzHaar-Hur trader, Vyrelord/Vyrelady consumer, Villager (Wendlewick) - no pins.
 */
final class Native950ThievingSkills15Spawns {
    private Native950ThievingSkills15Spawns() { }

    /** npc id, x, y, plane. */
    static final int[][] ROWS = {
        // Menaphite Thug (wiki "Menaphite Thug" map pins, Pollnivneach)
        {1905, 3333, 2952, 0}, {1905, 3338, 2946, 0}, {1905, 3338, 2950, 0}, {1905, 3342, 2958, 0}, {1905, 3344, 2950, 0},
        {1905, 3346, 2945, 0}, {1905, 3346, 2954, 0}, {1905, 3347, 2961, 0}, {1905, 3351, 2961, 0}, {1905, 3352, 2951, 0},
        // Monkey knife fighter (wiki "Monkey knife fighter" pins, Ape Atoll)
        {13212, 2749, 2796, 0}, {13212, 2749, 2799, 0}, {13212, 2751, 2801, 0}, {13212, 2753, 2797, 0}, {13212, 2755, 2800, 0},
        {13212, 2749, 2798, 1}, {13212, 2750, 2801, 1}, {13212, 2752, 2795, 1}, {13212, 2752, 2799, 1},
        {13212, 2748, 2799, 2}, {13212, 2752, 2800, 2}, {13212, 2753, 2796, 2},
        // Goebie scavenger (wiki pin, Mazcab)
        {17501, 4237, 825, 0},
        // Trainee archaeologist (wiki X,Y pins: Dig Site, Kharid-et, Everlight)
        {17490, 3380, 3379, 0}, {17491, 3364, 3186, 0}, {17490, 3738, 3212, 0},
        // Archaeologist (Dig Site, Everlight, Stormguard Citadel plane 1)
        {17496, 3356, 3401, 0}, {17497, 3797, 3184, 0}, {17496, 3433, 3731, 1},
        // Archaeology professor (Exam Centre, Everlight "Stadio debris")
        {17505, 3363, 3350, 0}, {17505, 3816, 3177, 0},
    };
    static final String[][] NAMES = {{"1905", "Menaphite Thug"}, {"13212", "Monkey knife fighter"}, {"17501", "Goebie scavenger"}, {"17490", "Trainee archaeologist"},
            {"17491", "Trainee archaeologist"}, {"17496", "Archaeologist"}, {"17497", "Archaeologist"}, {"17505", "Archaeology professor"}};

    static int region(int x, int y) { return ((x >> 6) << 8) + (y >> 6); }
    static Set<Integer> regions() { Set<Integer> out = new LinkedHashSet<>(); for (int[] r : ROWS) out.add(region(r[1], r[2])); return out; }
    static int rowsIn(int region) { int n = 0; for (int[] r : ROWS) if (region(r[1], r[2]) == region) n++; return n; }

    private static Object verified;
    static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || verified == Cache.STORE) return;
        for (String[] n : NAMES) {
            int id = Integer.parseInt(n[0]);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            boolean pickpocket = false;
            if (d != null && d.menuOptions != null) for (String o : d.menuOptions) if ("Pickpocket".equals(o)) pickpocket = true;
            if (d == null || !n[1].equals(d.name) || !pickpocket) throw new IllegalStateException("Changed thieving spawn NPC " + id);
            if (Native950ThievingTables.target(id) == null) throw new IllegalStateException("Thieving spawn NPC " + id + " has no target row");
        }
        verified = Cache.STORE;
    }

    private static final Map<Integer, List<NPC>> PLACED = new HashMap<>();
    static synchronized int populate(int region) {
        if (PLACED.containsKey(region) || rowsIn(region) == 0) return 0;
        List<NPC> placed = new ArrayList<>();
        for (int[] r : ROWS) {
            if (region(r[1], r[2]) != region) continue;
            try {
                NPC n = NPC.createNative950Diagnostic(r[0], new WorldTile(r[1], r[2], r[3]));
                Native950World.getInstance().addAuthoredNpc(n, null, 0);
                placed.add(n);
            } catch (RuntimeException refused) { /* this pin stays empty; the region is still marked */ }
        }
        PLACED.put(region, placed);
        return placed.size();
    }
    static boolean authoredRow(int id, int x, int y, int plane) {
        for (int[] r : ROWS) if (r[0] == id && r[1] == x && r[2] == y && r[3] == plane) return true;
        return false;
    }
    static synchronized void worldCleared() { PLACED.clear(); }
}
