package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Persistent per-item Fletching progress, carried by the existing item-state save/bank boundary. */
public final class Native950FletchingUnfinished {
    public static final int ID = 58111;
    private static final int MARKER = 0x40000000, PROGRESS_MASK = 0xffff;
    private static final long UUID_MARKER = 0x6L << 60;
    private Native950FletchingUnfinished() { }

    public static Item create(int product) {
        if (product < 1 || product > 65534) throw new IllegalArgumentException("Invalid unfinished Fletching product");
        Item item = new Item(ID, 1);
        ConcurrentHashMap<Key,Object> attributes = new ConcurrentHashMap<>();
        attributes.put(Key.ITEM_UUID, new UUID(UUID.randomUUID().getMostSignificantBits(), UUID_MARKER));
        item.setCharges(MARKER | product);
        item.setAttributes(attributes);
        return item;
    }

    public static boolean marked(Item item) {
        if (item == null || item.getId() != ID || item.getAmount() != 1 || (item.getCharges() & MARKER) == 0) return false;
        Object value = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        return value instanceof UUID && (((UUID)value).getLeastSignificantBits() & (0xfL << 60)) == UUID_MARKER;
    }
    public static int product(Item item) { return marked(item) ? item.getCharges() & 0xffff : -1; }
    public static int progress(Item item) { return marked(item) ? (int)(((UUID)item.getAttributes().get(Key.ITEM_UUID)).getLeastSignificantBits() & PROGRESS_MASK) : 0; }
    public static void progress(Item item, int progress) {
        if (!marked(item) || progress < 0 || progress > PROGRESS_MASK) throw new IllegalArgumentException("Invalid Fletching progress");
        UUID old = (UUID)item.getAttributes().get(Key.ITEM_UUID);
        item.getAttributes().put(Key.ITEM_UUID, new UUID(old.getMostSignificantBits(), UUID_MARKER | progress));
    }
    public static int first(Player player) {
        if (player != null) for (int slot = 0; slot < 28; slot++) if (marked(player.getInventory().getItem(slot))) return slot;
        return -1;
    }
    public static String examine(Item item) {
        Native950FletchingProjects.Row row = Native950FletchingProjects.row(product(item));
        if (row == null) return "An unfinished fletching item.";
        return "An unfinished " + row.name.toLowerCase(java.util.Locale.ROOT) + ". Progress: " + progress(item) + "/" + row.progress
                + " (" + (progress(item) * 100 / row.progress) + "%).";
    }
}
