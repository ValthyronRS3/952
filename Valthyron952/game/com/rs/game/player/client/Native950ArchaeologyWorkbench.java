package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BIG8 Archaeology: damaged-artefact storage in the [[Archaeologist's workbench]] (RS3 wiki, fetched 27 Sep 2026):
 * bought from the Archaeology Guild Shop (125 unique slots at Associate, 175 at Professor, 225 at Guildmaster), shared
 * by every workbench, no stack limit per artefact, and "damaged artefacts can be directly restored from the storage".
 * Saved in feature tag 84.
 */
public final class Native950ArchaeologyWorkbench {
    static final int[] CAPACITY = {0, 125, 175, 225};
    private static Set<Integer> damaged;
    private Native950ArchaeologyWorkbench() { }

    public static int capacity(Player p) { return CAPACITY[Native950ArchaeologyState.progress(p).workbenchTier]; }
    static synchronized Set<Integer> damaged() {
        if (damaged != null) return damaged;
        Set<Integer> out = new HashSet<>();
        for (Native950Production.Recipe r : Native950Archaeology.recipes())
            for (Item in : r.consumed()) if (Native950Archaeology.materialSlot(in.getId()) < 0 && Native950Production.name(in.getId()).endsWith("(damaged)")) out.add(in.getId());
        if (!out.isEmpty()) damaged = Collections.unmodifiableSet(out);
        return out;
    }
    public static boolean isDamaged(int id) { return damaged().contains(id); }
    public static int stored(Player p, int id) { Integer n = Native950ArchaeologyState.field(p).bench.get(id); return n == null ? 0 : n; }

    /** Moves every carried damaged artefact into the workbench, within the unique-slot capacity. */
    public static int store(Player p) {
        int cap = capacity(p);
        if (cap == 0) { p.sendMessage("Buy the workbench storage upgrade from Ezreal to store damaged artefacts."); return 0; }
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        int moved = 0; boolean full = false;
        for (int slot = 0; slot < p.getInventory().getItems().getSize(); slot++) {
            Item item = p.getInventory().getItems().get(slot);
            if (item == null || !isDamaged(item.getId())) continue;
            if (!f.bench.containsKey(item.getId()) && f.bench.size() >= cap) { full = true; continue; }
            int n = p.getInventory().getAmountOf(item.getId());
            if (n < 1 || !Native950Skilling.exchange(p, new Item[]{new Item(item.getId(), n)}, new Item[0])) continue;
            f.bench.merge(item.getId(), n, Integer::sum); moved += n;
        }
        if (moved > 0) Native950ArchaeologyState.storeField(p, f);
        p.sendMessage(moved > 0 ? "You store " + moved + " damaged artefact" + (moved == 1 ? "" : "s") + " in the workbench (" + f.bench.size() + "/" + cap + " kinds)."
                : full ? "Your workbench storage is full." : "You have no damaged artefacts to store.");
        return moved;
    }
    public static int withdraw(Player p, int id, int requested) {
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        Integer have = f.bench.get(id);
        if (have == null || requested < 1) return 0;
        int n = Math.min(have, Math.min(requested, p.getInventory().getFreeSlots()));
        if (n < 1 || !Native950Skilling.giveItems(p, new Item[]{new Item(id, n)})) { p.sendMessage("Your backpack is full."); return 0; }
        if (n == have) f.bench.remove(id); else f.bench.put(id, have - n);
        Native950ArchaeologyState.storeField(p, f);
        return n;
    }
    /** Restoring straight from storage: brings one stored damaged artefact the recipe needs into the backpack. */
    static void stage(Player p, Native950Production.Recipe r) {
        for (Item in : r.consumed()) {
            if (!isDamaged(in.getId()) || p.getInventory().getAmountOf(in.getId()) >= in.getAmount()) continue;
            if (stored(p, in.getId()) > 0 && p.getInventory().getFreeSlots() > 0) withdraw(p, in.getId(), in.getAmount() - p.getInventory().getAmountOf(in.getId()));
        }
    }
    static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject o) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        int cap = capacity(p);
        if (cap == 0) return out;
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        out.add(new Native950ProductionMenu.Choice("Store damaged artefacts (" + f.bench.size() + "/" + cap + " kinds)", () -> store(p)));
        for (Map.Entry<Integer, Integer> e : f.bench.entrySet()) {
            final int id = e.getKey();
            out.add(new Native950ProductionMenu.Choice("Withdraw " + Native950Production.name(id) + " (" + e.getValue() + " in the workbench)", n -> withdraw(p, id, n)));
        }
        return out;
    }
}
