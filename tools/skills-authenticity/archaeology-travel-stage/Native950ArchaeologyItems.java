package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BIG8 Archaeology backpack items (RS3 wiki, fetched 27 Sep 2026):
 * <ul>
 * <li>[[Archaeological soil box]] Fill / Empty / Inspect: up to 50 of each soil, 100/250/500 after the Guild shop
 *     upgrades; screening takes soil straight from the box.</li>
 * <li>[[Material manual]] Read, [[Hi-spec monocle]] Wear, [[Tarpaulin sheet]] Place, [[Archaeologist's tea]] Drink:
 *     a 20-minute buff (30 with the full master archaeologist's outfit), stackable to one hour.</li>
 * <li>Relics (Observe) describe the relic power they unlock at the mysterious monolith.</li>
 * <li>Tetracompass (unpowered) Power / (powered) Observe, Excavate and the ancient casket Open
 *     ({@link Native950ArchaeologyTetracompass}).</li>
 * </ul>
 */
public final class Native950ArchaeologyItems {
    public static final int SOIL_BOX = 49538;
    private Native950ArchaeologyItems() { }

    public static boolean handles(int itemId, String option) {
        if (option == null) return false;
        if (Native950ArchaeologyArtefactUi.handles(itemId, option)) return true;
        if (Native950ArchaeologyFixate.handlesItem(itemId, option)) return true;
        if (itemId == SOIL_BOX) return option.equals("Fill") || option.equals("Empty") || option.equals("Inspect");
        if (buffKind(itemId) >= 0) return option.equals("Read") || option.equals("Wear") || option.equals("Place") || option.equals("Drink");
        if (Native950ArchaeologyRelics.byRelic(itemId) != null) return option.equals("Observe");
        if (Native950ArchaeologyTravel.handlesItem(itemId, option)) return true;
        if (Native950ArchaeologyWorn.cape(itemId) && "Relic powers".equals(option)) return true; // BIG8P2: cape relic powers at banks
        if (Native950ArchaeologyDevices.handles(itemId, option)) return true; // BIG8P2: auto-screener, cup of soil tea
        if (Native950ArchaeologyRelicSources.handlesItem(itemId, option)) return true; // BIG8P2: Seed of the Charyou Tree
        if (Native950ArchaeologyJournalUi.handles(itemId, option)) return true; // BIG8P2: journal 685 / material storage
        return Native950ArchaeologyTetracompass.handles(itemId, option);
    }
    public static boolean item(Player p, int slot, int itemId, String option) {
        if (p == null || !handles(itemId, option)) return false;
        if (Native950ArchaeologyArtefactUi.handles(itemId, option)) return Native950ArchaeologyArtefactUi.open(p, slot, itemId);
        if (Native950ArchaeologyFixate.handlesItem(itemId, option)) return Native950ArchaeologyFixate.redeem(p, slot, option);
        if (itemId == SOIL_BOX) {
            if (option.equals("Fill")) return fill(p) > 0;
            if (option.equals("Empty")) return empty(p) > 0;
            inspect(p); return true;
        }
        int kind = buffKind(itemId);
        if (kind >= 0) return consume(p, slot, itemId, kind);
        Native950ArchaeologyRelics.Power power = Native950ArchaeologyRelics.byRelic(itemId);
        if (power != null) {
            p.sendMessage(Native950Production.name(itemId) + ": offer it at the mysterious monolith to unlock " + power.name + " - " + power.effect
                    + (Native950ArchaeologyRelics.unlocked(p, power.index) ? " (already unlocked)" : ""));
            return true;
        }
        if (Native950ArchaeologyTravel.handlesItem(itemId, option)) return Native950ArchaeologyTravel.item(p, slot, itemId);
        if (Native950ArchaeologyWorn.cape(itemId) && "Relic powers".equals(option)) return Native950ArchaeologyWorn.relicPowersAtBank(p); // BIG8P2
        if (Native950ArchaeologyDevices.handles(itemId, option)) return Native950ArchaeologyDevices.item(p, slot, itemId, option); // BIG8P2
        if (Native950ArchaeologyRelicSources.handlesItem(itemId, option)) return Native950ArchaeologyRelicSources.activateSeed(p); // BIG8P2
        if (Native950ArchaeologyJournalUi.handles(itemId, option)) return Native950ArchaeologyJournalUi.item(p, option); // BIG8P2
        return Native950ArchaeologyTetracompass.item(p, slot, itemId, option);
    }

    // ------------------------------------------------------------------ soil box
    static List<Native950ArchaeologyData.Soil> soils() { return Native950ArchaeologyData.soils(); }
    static boolean isSoil(int id) { for (Native950ArchaeologyData.Soil s : soils()) if (s.item == id) return true; return false; }
    public static int stored(Player p, int soil) { Integer n = Native950ArchaeologyState.soil(p).box.get(soil); return n == null ? 0 : n; }
    public static int fill(Player p) {
        if (!p.getInventory().containsItem(SOIL_BOX, 1)) return 0;
        Native950ArchaeologyState.Soil s = Native950ArchaeologyState.soil(p);
        int cap = Native950ArchaeologyGuild.soilCapacity(p), moved = 0; boolean full = false;
        for (Native950ArchaeologyData.Soil soil : soils()) {
            int carried = p.getInventory().getAmountOf(soil.item);
            if (carried < 1) continue;
            int have = s.box.containsKey(soil.item) ? s.box.get(soil.item) : 0, room = Math.max(0, cap - have), n = Math.min(room, carried);
            if (n < carried) full = true;
            if (n < 1) continue;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(soil.item, n)}, new Item[0])) continue;
            s.box.put(soil.item, have + n); moved += n;
        }
        if (moved > 0) Native950ArchaeologyState.storeSoil(p, s);
        if (moved == 0) p.sendMessage(full ? "Your soil box is full." : "You have no soil to put in your soil box.");
        else p.sendMessage("You fill your soil box with " + moved + " soil." + (full ? " Your soil box is full! Soil can be screened directly from the soil box." : ""));
        return moved;
    }
    public static int empty(Player p) {
        Native950ArchaeologyState.Soil s = Native950ArchaeologyState.soil(p);
        int moved = 0;
        for (Map.Entry<Integer, Integer> e : new ArrayList<>(s.box.entrySet())) {
            int n = e.getValue();
            while (n > 0 && !Native950Skilling.canGiveItems(p, new Item[]{new Item(e.getKey(), n)})) n--;
            if (n < 1 || !Native950Skilling.giveItems(p, new Item[]{new Item(e.getKey(), n)})) continue;
            if (n == e.getValue()) s.box.remove(e.getKey()); else s.box.put(e.getKey(), e.getValue() - n);
            moved += n;
        }
        if (moved > 0) Native950ArchaeologyState.storeSoil(p, s);
        p.sendMessage(moved > 0 ? "You empty " + moved + " soil from your soil box." : "Your soil box is empty or your backpack is full.");
        return moved;
    }
    public static void inspect(Player p) {
        Native950ArchaeologyState.Soil s = Native950ArchaeologyState.soil(p);
        if (s.box.isEmpty()) { p.sendMessage("Your soil box is empty (capacity " + Native950ArchaeologyGuild.soilCapacity(p) + " of each soil)."); return; }
        StringBuilder b = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : s.box.entrySet()) { if (b.length() > 0) b.append(", "); b.append(e.getValue()).append(" x ").append(Native950Production.name(e.getKey())); }
        p.sendMessage("Soil box (" + Native950ArchaeologyGuild.soilCapacity(p) + " each): " + b + ".");
    }
    /** Screening draws from the backpack first, then the soil box. */
    static boolean takeSoil(Player p, int soil) {
        if (p.getInventory().containsItem(soil, 1)) return Native950Skilling.exchange(p, new Item[]{new Item(soil, 1)}, new Item[0]);
        Native950ArchaeologyState.Soil s = Native950ArchaeologyState.soil(p);
        Integer n = s.box.get(soil);
        if (n == null || n < 1 || !p.getInventory().containsItem(SOIL_BOX, 1)) return false;
        if (n == 1) s.box.remove(soil); else s.box.put(soil, n - 1);
        Native950ArchaeologyState.storeSoil(p, s);
        return true;
    }
    static int soilAvailable(Player p, int soil) {
        return p.getInventory().getAmountOf(soil) + (p.getInventory().containsItem(SOIL_BOX, 1) ? stored(p, soil) : 0);
    }

    // --------------------------------------------------------------------- buffs
    static final int[] BUFF_ITEMS = {49946, 49947, 49948, 49949};
    static final String[] BUFF_NAMES = {"material manual", "hi-spec monocle", "tarpaulin sheet", "archaeologist's tea"};
    static int buffKind(int itemId) { for (int i = 0; i < BUFF_ITEMS.length; i++) if (BUFF_ITEMS[i] == itemId) return i; return -1; }
    public static boolean consume(Player p, int slot, int itemId, int kind) {
        Native950ArchaeologyState.Soil s = Native950ArchaeologyState.soil(p);
        long before = s.buffMs[kind];
        if (before >= Native950ArchaeologyBoosts.BUFF_CAP_MS) { p.sendMessage("Your " + BUFF_NAMES[kind] + " effect is already at the one-hour maximum."); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(itemId, 1)}, new Item[0])) return false;
        long after = Math.min(Native950ArchaeologyBoosts.BUFF_CAP_MS, before + Native950ArchaeologyBoosts.buffDuration(p));
        s.buffMs[kind] = after; Native950ArchaeologyState.storeSoil(p, s);
        if (before + Native950ArchaeologyBoosts.buffDuration(p) > Native950ArchaeologyBoosts.BUFF_CAP_MS)
            p.sendMessage("The effect can only be topped up to 60 minutes.");
        p.sendMessage("Your " + BUFF_NAMES[kind] + " effect lasts for " + (after / 60_000L) + " minutes.");
        return true;
    }
    public static long buffRemaining(Player p, int kind) { return Native950ArchaeologyState.soil(p).buffMs[kind]; }
}
