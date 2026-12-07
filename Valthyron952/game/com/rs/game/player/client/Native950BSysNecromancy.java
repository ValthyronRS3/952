package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS11P2 necromancy: the Necromancy system module (module id 166, the necromancy agent's reserved id; save budget 0 -
 * state lives in feature tag 141, not tag 40). It exists for the one thing only the module hooks give: per-viewer NPC
 * drawing. The Spirit of Accomplishment / Spirit of Mastery "appear when the player reaches level 99 / 120 Necromancy"
 * ([[The Spirit of Accomplishment]], [[The Spirit of Mastery]]). It also routes their Trade option and the Necromancy
 * cape's backpack "Alteration glyph" option, and places the two spirits on the City of Um dock (a module population,
 * so the shared City of Um row counters in necromancy-spawns-950.tsv stay unchanged). All logic is in
 * {@link Native950NecromancyCape}.
 */
final class Native950BSysNecromancy implements Native950BossModule {
    static final String KEY = "sys:necromancy";

    @Override public String key() { return KEY; }

    /** {npc, x, y, plane}: the wiki's {{NPC map}} pins, clear on the 950 collision map (NecromancyP2Probe). */
    static final int[][] SPAWNS = {
            {Native950NecromancyCape.SPIRIT_OF_ACCOMPLISHMENT, 1078, 1723, 1},
            {Native950NecromancyCape.SPIRIT_OF_MASTERY, 1077, 1715, 1}};
    private final Map<Integer, List<NPC>> placed = new HashMap<Integer, List<NPC>>();

    @Override public int populateRegion(int region) {
        if (placed.containsKey(region)) return 0;
        List<NPC> list = new ArrayList<NPC>();
        for (int[] row : SPAWNS) {
            WorldTile tile = new WorldTile(row[1], row[2], row[3]);
            if (tile.getRegionId() != region || !Native950NecromancyAssets.npc(row[0])) continue;
            NPC n = NPC.createNative950Diagnostic(row[0], tile);
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            list.add(n);
        }
        if (!list.isEmpty()) placed.put(region, list);
        return list.size();
    }
    @Override public boolean isAuthoredRow(int id, int x, int y, int plane) {
        for (int[] row : SPAWNS) if (row[0] == id && row[1] == x && row[2] == y && row[3] == plane) return true;
        return false;
    }
    @Override public void worldCleared() { placed.clear(); }

    @Override public int[] npcIds() { return new int[] {Native950NecromancyCape.SPIRIT_OF_ACCOMPLISHMENT, Native950NecromancyCape.SPIRIT_OF_MASTERY, Native950NecromancyAustin.AUSTIN}; } // NECROFEATURES: Austin
    @Override public int[] itemIds() {
        int[] capes = Native950NecromancyCape.GLYPH_CAPES, extras = Native950NecromancyRitualExtras.ITEMS, books = Native950NecromancyGrimoire.GRIMOIRES;
        int[] ids = java.util.Arrays.copyOf(capes, capes.length + extras.length + books.length + 1);
        ids[ids.length - 1] = Native950NecromancyAustin.ADD_ON; // NECROFEATURES: ritualist's mask add-on
        System.arraycopy(extras, 0, ids, capes.length, extras.length);
        System.arraycopy(books, 0, ids, capes.length + extras.length, books.length);
        return ids;
    }

    @Override public boolean visible(Player viewer, NPC n) { return Native950NecromancyCape.visible(viewer, n) && Native950NecromancyAustin.visible(viewer, n); }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (Native950NecromancyAustin.handlesNpc(n, option)) return Native950NecromancyAustin.visible(p, n); // NECROFEATURES: Austin's Place
        return Native950NecromancyCape.handlesNpc(n, option) && Native950NecromancyCape.visible(p, n);
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (Native950NecromancyAustin.handlesNpc(n, option)) { if (Native950NecromancyAustin.visible(p, n)) Native950NecromancyAustin.interact(p, n, option); return; } // NECROFEATURES
        if (handlesNpc(p, n, option)) Native950NecromancyCape.trade(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        return Native950NecromancyCape.handlesItem(id, option) || Native950NecromancyRitualExtras.handlesItem(id, option)
                || Native950NecromancyGrimoire.handlesItem(id, option) || Native950NecromancyAustin.handlesItem(id, option);
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (Native950NecromancyCape.handlesItem(id, option)) Native950NecromancyCape.chooseGlyph(p);
        else if (Native950NecromancyRitualExtras.handlesItem(id, option)) Native950NecromancyRitualExtras.use(p, id);
        else if (Native950NecromancyGrimoire.handlesItem(id, option)) Native950NecromancyGrimoire.operate(p, id);
        else if (Native950NecromancyAustin.handlesItem(id, option)) Native950NecromancyAustin.addToMask(p); // NECROFEATURES
    }
    @Override public boolean handlesPair(Player p, int a, int b) { return Native950NecromancyAustin.handlesPair(a, b); } // NECROFEATURES: add-on on mask
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        return Native950NecromancyAustin.handlesPair(idA, idB) && Native950NecromancyAustin.addToMask(p);
    }
}
