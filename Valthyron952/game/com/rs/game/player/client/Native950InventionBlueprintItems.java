package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * The three tradeable blueprint items of Ancient Invention (RS3 wiki "'Ancient gizmos' blueprint", "'Ancient tools'
 * blueprint", "'XP Capacitor' blueprint"): "Studying it unlocks the discovery project"; the Invention level needed
 * to study it is the blueprint's own level and may be boosted; once unlocked, studying again says "There is nothing
 * new for you to learn from this blueprint." Until a project is unlocked the workbench does not offer it.
 *
 * <p>Saved in Native950FeatureState tag 76 (BIG8 invention range): version byte + one bit per project. A player who
 * had already discovered one of these blueprints keeps it (the discovered bitset is untouched).
 */
public final class Native950InventionBlueprintItems {
    public static final int TAG = 76, VERSION = 1;
    /** Tradeable item id, blueprint id (DB column 0), untradeable item id. */
    static final int[][] ITEMS = {{50109, 153, 50111}, {50112, 154, 50114}, {50115, 155, 50117}};

    private Native950InventionBlueprintItems() {}

    static int blueprintFor(int itemId) { for (int[] r : ITEMS) if (r[0] == itemId || r[2] == itemId) return r[1]; return -1; }

    static int bit(int blueprintId) { for (int i = 0; i < ITEMS.length; i++) if (ITEMS[i][1] == blueprintId) return i; return -1; }

    static int flags(Player p) {
        byte[] raw = Native950FeatureState.stored(p).get(TAG);
        return raw != null && raw.length == 2 && raw[0] == VERSION ? raw[1] & 7 : 0;
    }

    public static boolean unlocked(Player p, int blueprintId) {
        if (!Native950InventionUnlocks.unlocked(p, blueprintId)) return false;
        if (blueprintId == 146) return Native950HunterMarkShop.blueprintUnlocked(p);
        int bit = bit(blueprintId);
        return bit < 0 || (flags(p) & (1 << bit)) != 0 || Native950InventionDiscovery.discoveredId(p, blueprintId);
    }

    /** True for a blueprint whose discovery project must first be unlocked by studying its item. */
    public static boolean locked(Player p, int blueprintId) { return !unlocked(p, blueprintId); }

    public static boolean handlesItem(int itemId, String option) { return blueprintFor(itemId) > 0 && "Study".equalsIgnoreCase(option); }

    public static boolean study(Player p, int slot, int itemId) {
        int blueprint = blueprintFor(itemId);
        if (p == null || blueprint < 0 || slot < 0 || slot >= 28) return false;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return false;
        String why = Native950Invention.requirement(p);
        if (why != null) { p.sendMessage(why); return false; }
        if (unlocked(p, blueprint)) { p.sendMessage("There is nothing new for you to learn from this blueprint."); return false; }
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byId(blueprint);
        if (b != null && p.getSkills().getLevel(Skills.INVENTION) < b.level) { p.sendMessage("You need level " + b.level + " Invention to study this blueprint."); return false; }
        int next = flags(p) | (1 << bit(blueprint));
        byte[] encoded = {VERSION, (byte) next};
        try { Native950FeatureState.stored(p).with(TAG, encoded); } catch (IllegalArgumentException full) { return false; }
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{itemId}, new int[]{1}, new Item[0],
                () -> p.getInventory().getItem(slot) == held && !unlocked(p, blueprint))) return false;
        Native950FeatureState.put(p, TAG, encoded);
        p.getInventory().refresh();
        p.sendMessage("You study the blueprint. You can now discover " + (b == null ? "it" : b.name) + " at an inventor's workbench.");
        return true;
    }
}
