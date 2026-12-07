package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;
import java.util.*;

/**
 * SKILLS11 necromancy: the "crafted at least once" wield rule for Necromancy gear upgraded at the soul
 * forge (audit B-5 / A-3).
 *
 * <p>Wiki: Death guard - "To equip any tier of death guard, a player must first have crafted that tier
 * themselves"; Skull lantern - the same for every tier; Deathwarden robe armour - "they can only be worn
 * after the player has personally crafted that piece at least once ... 'You must have crafted this item
 * at least once in order to wear it.'"; Deathdealer robe armour - "To equip a piece of deathdealer robes,
 * players must first have crafted it themselves, receiving a message 'You need to have crafted this item
 * at least once in order to wear it.'". The base tier 10 pieces (the free starter set) carry no such rule.</p>
 *
 * <p>The gated items are exactly the outputs of the cache's soul-forge upgrade records
 * ({@link Native950NecromancyAssets#forgeUpgrades()}); crafting one records its id in the Necromancy
 * progress block (feature tag 141).</p>
 */
public final class Native950NecromancyCrafted {
    public static final String WARDEN_MESSAGE = "You must have crafted this item at least once in order to wear it.";
    public static final String OTHER_MESSAGE = "You need to have crafted this item at least once in order to wear it.";

    private Native950NecromancyCrafted() { }

    /**
     * SKILLS11P2 necromancy: the item an augmented (charged or uncharged) copy was made from. The cache names it in param
     * 5525 (Invention augmentor original, the same link Native950InventionItems.augmentedId checks); param 5524 is the
     * augmentation kind 1..3. Any other id is returned unchanged.
     */
    static int unaugmented(int itemId) {
        ItemDefinitions d = Native950CacheItems.definition(itemId);
        if (d == null) return itemId;
        int kind = d.getCSOpcode(5524, 0), original = d.getCSOpcode(5525, 0);
        return kind >= 1 && kind <= 3 && original > 0 && original != itemId ? original : itemId;
    }

    /** Every forge-upgrade output id (unnoted). */
    public static Set<Integer> gated() {
        Set<Integer> out = new HashSet<Integer>();
        for (Native950Production.Recipe recipe : Native950NecromancyAssets.forgeUpgrades())
            out.add(recipe.produced()[0].getId());
        return out;
    }

    static void recordForge(Player player, Native950Production.Recipe recipe) {
        if (player == null || recipe == null || recipe.produced().length == 0) return;
        int id = recipe.produced()[0].getId();
        if (gated().contains(id)) Native950NecromancyStorage.recordCrafted(player, id);
    }

    /** Equip refusal for an ungated crafted-once item, or null. */
    public static String equipRefusal(Player player, int itemId) {
        if (player == null || !player.isNative950()) return null;
        itemId = unaugmented(itemId); // SKILLS11P2 necromancy: an augmented copy is judged as the item it was made from
        if (!gated().contains(itemId) || Native950NecromancyStorage.crafted(player, itemId)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        String name = d == null || d.getName() == null ? "" : d.getName().toLowerCase(Locale.ROOT);
        return name.startsWith("deathwarden") ? WARDEN_MESSAGE : OTHER_MESSAGE;
    }
}
