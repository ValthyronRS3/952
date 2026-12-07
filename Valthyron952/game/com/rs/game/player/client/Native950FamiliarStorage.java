package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Beast-of-burden carrying space. The slot count is the familiar NPC's own cache parameter 379, which matches
 * the wiki's Beasts of Burden table exactly. The Follower-details familiar inventory is not bound in this cache
 * (see reports/summoning-audit.md O-1), so the contents are reached through the familiar's own Store/Withdraw
 * options and through the bank's familiar components instead.
 */
public final class Native950FamiliarStorage {
    public static final int MAX_SLOTS = 32;
    /** Rune, pure and impure essence may only ride an abyssal familiar. */
    static final int[] ESSENCE = { 1436, 7936, 7937 };
    static final int[] ABYSSAL_POUCHES = { 12035, 12037, 12796 };
    /** Dropped contents keep the ordinary five-minute ground lifetime. */
    static final int GROUND_SECONDS = 300;
    private static final Object KEY = new Object();

    private Native950FamiliarStorage() { }

    private static List<Item> held(Player p) {
        Object found = p.getTemporaryAttributtes().get(KEY);
        if (found instanceof List) return castList(found);
        List<Item> made = new ArrayList<Item>();
        p.getTemporaryAttributtes().put(KEY, made);
        return made;
    }

    @SuppressWarnings("unchecked")
    private static List<Item> castList(Object value) { return (List<Item>) value; }

    public static int used(Player p) { return p == null ? 0 : held(p).size(); }
    /** bankui: the live carried list for the bank's beast-of-burden view (517:35, container 530). */
    static List<Item> live(Player p) { return held(p); }
    public static int capacity(Player p) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        return f == null ? 0 : f.storage;
    }
    public static List<Item> contents(Player p) { return Collections.unmodifiableList(new ArrayList<Item>(held(p))); }

    static boolean abyssalPouch(int pouchId) { for (int id : ABYSSAL_POUCHES) if (pouchId == id) return true; return false; }

    static boolean abyssal(Player p) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null) return false;
        for (int id : ABYSSAL_POUCHES) if (f.pouchId == id) return true;
        return false;
    }

    /**
     * Untradeables never ride a familiar, and essence rides only the three abyssal familiars
     * ([[Beasts of Burden]]). "Untradeable" here is the cache's own marker -- item parameters 59 and 1047, the
     * same pair Native950Banking uses -- rather than the engine's 910 ItemConstants.isTradeable table, which
     * misclassifies all four Summoning charms as untradeable and would make a beast of burden useless for the
     * one job players actually give it. The difference is recorded in reports/summoning.md.
     */
    public static String refusal(Player p, Item item) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || Native950Familiars.activeNpc(p) == null) return "You have no familiar with you.";
        if (f.storage <= 0) return "Your familiar cannot carry items.";
        if (item == null || item.getAmount() < 1) return "That item has changed.";
        if (!Native950Familiars.ordinary(item)) return "Your familiar will not carry a modified item.";
        for (int id : ESSENCE) if (item.getId() == id && !abyssal(p)) return "Only an abyssal familiar will carry essence.";
        String special = Native950FamiliarForaging.storeRefusal(f, item.getId()); // SKILLS11 summoning: forager / abyssal / soil / memory-only carriers
        if (special != null) return special;
        if (!Native950Banking.bankable(Native950CacheItems.definition(item.getId())))
            return "Your familiar will not carry an untradeable item.";
        return null;
    }

    /** Stores as much of the backpack as the familiar can take; never partially consumes a rejected stack. */
    public static int storeBackpack(Player p) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || f.storage <= 0) return 0;
        List<Item> bag = held(p);
        int moved = 0;
        // A committed slot exchange may compact the backpack, so rescan from the start after every move.
        for (boolean progress = true; progress && bag.size() < f.storage; ) {
            progress = false;
            for (int slot = 0; slot < 28; slot++) {
                Item item = p.getInventory().getItem(slot);
                if (item == null || refusal(p, item) != null) continue;
                int amount = item.getAmount();
                if (!Native950Skilling.exchangeSlot(p, slot, item.getId(), amount, new Item[0])) continue;
                bag.add(new Item(item.getId(), amount));
                moved++; progress = true; break;
            }
        }
        return moved;
    }

    /** Returns everything the backpack can take; anything that will not fit stays with the familiar. */
    public static int withdrawAll(Player p) {
        List<Item> bag = held(p);
        int moved = 0;
        for (int i = 0; i < bag.size(); ) {
            Item item = bag.get(i);
            if (!Native950Skilling.giveItems(p, new Item[] { new Item(item.getId(), item.getAmount()) })) { i++; continue; }
            bag.remove(i);
            moved++;
        }
        return moved;
    }

    /** The familiar drops what it carried when it expires or dies; nothing is silently destroyed. */
    public static void dropAll(Player p, String message) {
        List<Item> bag = held(p);
        if (bag.isEmpty()) return;
        NPC npc = Native950Familiars.activeNpc(p);
        WorldTile tile = npc != null ? new WorldTile(npc.getCoordFaceX(npc.getSize()), npc.getCoordFaceY(npc.getSize()), npc.getPlane())
                : new WorldTile(p.getX(), p.getY(), p.getPlane());
        for (Item item : new ArrayList<Item>(bag)) World.addGroundItem(item, tile, p, true, GROUND_SECONDS);
        bag.clear();
        if (message != null) p.sendMessage(message);
    }

    /** Logout and dismissal clear the carried list; it is saved by Native950SkillProgress first. */
    static void removeScoped(Player p,int low,int high){held(p).removeIf(item->item.getId()>=low&&item.getId()<=high);}
    public static void discard(Player p) { held(p).clear(); }

    /**
     * Bank interface 517 component 45 is retail's "deposit everything your familiar carries". The carried list is
     * this skill's own bounded state. Commit each stack through the native bank boundary before removing it
     * from the familiar, so a full bank or integer overflow cannot destroy the source.
     */
    public static int depositToBank(Player p) {
        if (p == null || p.getBank() == null) return 0;
        Native950Containers containers = Native950Banking.available(p, p.getBank());
        if (containers == null) return 0;
        List<Item> bag = held(p);
        int moved = 0;
        for (Item item : new ArrayList<Item>(bag)) {
            if (!depositStoredItem(p, containers, item)) continue;
            bag.remove(item);
            moved++;
        }
        if (moved > 0) p.getBank().refreshItems();
        return moved;
    }

    /** Essence stacks the Abyssal Titan's Essence Shipment would ship, in the backpack and on the familiar. */
    public static int essenceCount(Player p) {
        if (p == null) return 0;
        int stacks = 0;
        for (int id : ESSENCE) {
            for (int slot = 0; slot < 28; slot++) {
                Item item = p.getInventory().getItem(slot);
                if (item != null && item.getId() == id) stacks++;
            }
            for (Item item : held(p)) if (item.getId() == id) stacks++;
        }
        return stacks;
    }

    /**
     * "Sends all essence (pure and rune) in the player's and the titan's inventory to the bank."
     * ([[Special moves]]). Returns the number of stacks actually banked; anything the bank cannot hold stays put.
     */
    public static int bankEssence(Player p) {
        if (p == null || p.getBank() == null) return 0;
        Native950Containers containers = Native950Banking.available(p, p.getBank());
        if (containers == null) return 0;
        int moved = 0;
        for (int id : ESSENCE) {
            for (int slot = 0; slot < 28; slot++) {
                Item item = p.getInventory().getItem(slot);
                if (item == null || item.getId() != id || !Native950Familiars.ordinary(item)) continue;
                int amount = item.getAmount();
                if (!Native950Banking.deposit(p, p.getBank(), slot, amount, false, 14)) continue;
                moved++;
            }
            List<Item> bag = held(p);
            for (Item item : new ArrayList<Item>(bag)) {
                if (item.getId() != id || !depositStoredItem(p, containers, item)) continue;
                bag.remove(item);
                moved++;
            }
        }
        if (moved > 0) p.getBank().refreshItems();
        return moved;
    }

    /** Commit a complete familiar stack only after native capacity, overflow and note checks succeed. */
    private static boolean depositStoredItem(Player p, Native950Containers containers, Item item) {
        if (Native950Banking.available(p, p.getBank()) != containers || !Native950Familiars.ordinary(item)) return false;
        int id = item.getId();
        com.rs.cache.loaders.ItemDefinitions type = Native950CacheItems.definition(id);
        if (!Native950Banking.bankable(type)) return false;
        for (int depth = 0; type.noted; depth++) {
            if (depth >= 16) return false;
            id = type.certId;
            type = Native950CacheItems.definition(id);
            if (type == null) return false;
        }
        return Native950Banking.bankable(type) && containers.itemType(id) != null
                && containers.receiveBankItem(new Item(id, item.getAmount())).moved == item.getAmount();
    }

    public static void openFromFamiliar(Player p, NPC npc, String option) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        if (f == null || f.storage <= 0) { p.sendMessage("Your familiar cannot carry items."); return; }
        p.getDialogueManager().startDialogue(new Native950FamiliarStorageDialogue(npc, option));
    }

    // ---- SKILLS11 summoning: forager / special-move produce ---------------------------------------------
    /**
     * Adds produce the familiar made itself (a forager's finds, Cheese Feast, Siphon Self). Stackable items join an
     * existing stack; others take one carrying slot each. Returns how many were added; nothing is added past capacity.
     */
    static int forage(Player p, int id, int amount) {
        int capacity = capacity(p);
        if (p == null || capacity <= 0 || amount < 1) return 0;
        List<Item> bag = held(p);
        com.rs.cache.loaders.ItemDefinitions type = Native950CacheItems.definition(id);
        boolean stackable = type != null && type.isStackable();
        if (stackable) {
            for (Item item : bag) if (item.getId() == id) { item.setAmount(item.getAmount() + amount); return amount; }
            if (bag.size() >= capacity) return 0;
            bag.add(new Item(id, amount)); return amount;
        }
        int added = 0;
        while (added < amount && bag.size() < capacity) { bag.add(new Item(id, 1)); added++; }
        return added;
    }
    static boolean carries(Player p, int id) { for (Item item : held(p)) if (item.getId() == id) return true; return false; }
    /** Removes one of an item the familiar carries (Mammoth Feast eats one piece of food). */
    static boolean takeOne(Player p, int id) {
        List<Item> bag = held(p);
        for (int i = 0; i < bag.size(); i++) {
            Item item = bag.get(i);
            if (item.getId() != id) continue;
            if (item.getAmount() > 1) item.setAmount(item.getAmount() - 1); else bag.remove(i);
            return true;
        }
        return false;
    }

    // ---- persistence ---------------------------------------------------------------------------------
    /** {specialPoints, id, amount, id, amount, ...} - one bounded block beside the familiar snapshot. */
    public static int[] snapshot(Player p) {
        List<Item> bag = held(p);
        int[] result = new int[1 + bag.size() * 2];
        result[0] = Native950Familiars.specialPoints(p);
        for (int i = 0; i < bag.size(); i++) { result[1 + i * 2] = bag.get(i).getId(); result[2 + i * 2] = bag.get(i).getAmount(); }
        return result;
    }

    public static int[] validateSnapshot(int[] a) {
        if (a == null || a.length < 1 || a.length % 2 != 1 || (a.length - 1) / 2 > MAX_SLOTS)
            throw new IllegalArgumentException("Invalid saved familiar storage");
        if (a[0] < 0 || a[0] > Native950Familiars.MAX_SPECIAL) throw new IllegalArgumentException("Invalid saved special-move points");
        for (int i = 1; i < a.length; i += 2) {
            if (a[i] < 1 || a[i] > 65534 || a[i + 1] < 1) throw new IllegalArgumentException("Invalid saved carried item");
        }
        return a.clone();
    }

    public static void restore(Player p, int[] snapshot) {
        int[] a = validateSnapshot(snapshot);
        List<Item> bag = held(p);
        bag.clear();
        Native950Familiars.restoreSpecial(p, a[0]);
        int capacity = Native950Familiars.custodyCapacity(p);
        for (int i = 1; i < a.length; i += 2) {
            // A carried list longer than the restored familiar's capacity is a corrupt save, not a bonus.
            if (bag.size() >= capacity) throw new IllegalArgumentException("Saved familiar storage exceeds its capacity");
            bag.add(new Item(a[i], a[i + 1]));
        }
    }
}
