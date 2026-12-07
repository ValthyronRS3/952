package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;

import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SKILLS11: item 47068 "Unfinished smithing item" as a real, persistent backpack item (RS3 wiki "Unfinished smithing item":
 * "When a Smithing project is begun, the materials are consumed to create an unfinished smithing item ... One unfinished
 * smithing item is created per output. Upon completion, it is replaced with the item being created." and "If multiple
 * unfinished smithing items are carried, the one that is first in the backpack will be worked on (or reheated at a forge)").
 *
 * <p>RS3 keeps the project in item vars. This server keeps it in the two per-instance fields {@link Native950ItemState}
 * already saves, banks and trades for every unique item (the same technique as {@link Native950PofItems}): the charges word
 * and the instance UUID. Old saves are unaffected (no player-file format change).
 * <pre>
 * charges (31 bits): 0x40000000 marker | product id 0-15 | heat 16-28
 * uuid lsb (64 bits): progress 0-16 | cape bonus 17 | high-heat history 18-19 | Superheat-only cycle 20 | 0x5 marker 60-63 (msb: random instance identity)
 * </pre>
 * An unmarked 47068 (no project) is inert: it can only be destroyed, like retail's "cannot be turned back into the materials".
 */
public final class Native950SmithingUnfinished {
    private Native950SmithingUnfinished() { }
    /** Cache item 47068 "Unfinished smithing item" (dumps/items.txt). */
    public static final int ID = 47068;
    private static final int MARKER = 0x40000000;
    private static final long LSB_MARKER = 0x5L << 60, LSB_MASK = 0xFL << 60;
    static final int MAX_HEAT = 8191, MAX_PROGRESS = (1 << 17) - 1;
    private static final Random IDS = new Random();

    /** A fresh unfinished item for {@code product} at the given heat, no progress. */
    public static Item create(int product, int heat) {
        if (product < 1 || product > 65535) throw new IllegalArgumentException("Invalid950 unfinished product");
        Item item = new Item(ID, 1);
        write(item, product, heat, 0, false, new UUID(IDS.nextLong() | 1L, LSB_MARKER));
        return item;
    }

    /** Turns a plain 47068 (just produced from the materials) into a fresh project in place. */
    static void stamp(Item item, int product, int heat) {
        if (item == null || item.getId() != ID || item.getAmount() != 1 || product < 1 || product > 65535) throw new IllegalArgumentException("Invalid950 unfinished item");
        write(item, product, heat, 0, false, new UUID(IDS.nextLong() | 1L, LSB_MARKER));
    }

    /** True for a 47068 that carries a project. */
    public static boolean marked(Item item) {
        if (item == null || item.getId() != ID || item.getAmount() != 1 || (item.getCharges() & MARKER) == 0) return false;
        Object key = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        return key instanceof UUID && (((UUID) key).getLeastSignificantBits() & LSB_MASK) == LSB_MARKER;
    }

    public static int product(Item item) { return marked(item) ? item.getCharges() & 0xFFFF : -1; }
    public static int heat(Item item) { return marked(item) ? item.getCharges() >>> 16 & MAX_HEAT : 0; }
    public static int progress(Item item) { return marked(item) ? (int) (lsb(item) & MAX_PROGRESS) : 0; }
    /** Smithing cape perk: "whenever reheating an unfinished smithing item, the next strike generates +5 base progress". */
    public static boolean capeBonus(Item item) { return marked(item) && (lsb(item) >> 17 & 1) != 0; }

    private static long lsb(Item item) { return ((UUID) item.getAttributes().get(Key.ITEM_UUID)).getLeastSignificantBits(); }

    /** Rewrites the project in place, keeping the instance identity half of the UUID. */
    public static void update(Item item, int heat, int progress, boolean cape) {
        if (!marked(item)) throw new IllegalArgumentException("Not an unfinished smithing project");
        UUID old = (UUID) item.getAttributes().get(Key.ITEM_UUID);
        write(item, product(item), heat, progress, cape, old);
    }

    private static void write(Item item, int product, int heat, int progress, boolean cape, UUID identity) {
        int h = Math.max(0, Math.min(MAX_HEAT, heat)), pr = Math.max(0, Math.min(MAX_PROGRESS, progress));
        long lsb = LSB_MARKER | pr | (cape ? 1L : 0L) << 17 | (identity.getLeastSignificantBits() & (7L << 18));
        ConcurrentHashMap<Key, Object> attributes = new ConcurrentHashMap<>();
        attributes.put(Key.ITEM_UUID, new UUID(identity.getMostSignificantBits(), lsb));
        // Item.setCharges ignores a value whose sum with the old charges overflows, so clear first (both carry the marker).
        item.setCharges(0);
        item.setCharges(MARKER | (product & 0xFFFF) | h << 16);
        item.setAttributes(attributes);
    }

    /** First backpack slot holding a marked unfinished item whose product satisfies {@code accept}, or -1. */
    public static int first(Player p, java.util.function.IntPredicate accept) {
        if (p == null || p.getInventory() == null) return -1;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (marked(item) && (accept == null || accept.test(product(item)))) return slot;
        }
        return -1;
    }

    /** Number of marked unfinished items in the backpack. */
    public static int count(Player p) {
        int n = 0;
        if (p != null && p.getInventory() != null) for (int slot = 0; slot < 28; slot++) if (marked(p.getInventory().getItem(slot))) n++;
        return n;
    }

    /**
     * Examine text in the wiki's format: "An unfinished [item name]. Heat: [n]/[n] ([n]%). Progress: [n]/[n] ([n]%) XP
     * remaining: [n]" (Unfinished smithing item infobox).
     */
    public static String examine(Player p, Item item) {
        Native950SmithingProject project = Native950SmithingProject.view(p, item);
        if (project == null) return "An unfinished smithing item.";
        String name = Native950Production.name(project.productId);
        return "An unfinished " + (name == null ? "item" : name.toLowerCase(java.util.Locale.ROOT)) + ". Heat: " + project.heat + "/" + project.maximumHeat
                + " (" + project.heatPercent() + "%). Progress: " + project.progress + "/" + project.required + " (" + project.progressPercent()
                + "%) XP remaining: " + String.format(java.util.Locale.ROOT, "%.1f", project.xpRemaining());
    }
}
