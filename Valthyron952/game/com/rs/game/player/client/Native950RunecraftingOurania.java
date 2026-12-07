package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ourania (ZMI) altar output.
 *
 * RS3 wiki, Ourania Runecrafting Altar: "It converts pure essence into an assortment of random runes
 * without a chance of bonus runes being created. The altar, which requires no talisman, tiara or
 * staff to enter, gives 1.5x the normal experience for every rune crafted. Players do not need a
 * specific Runecrafting level in order to craft at this altar... Crafting runes at the Ourania Altar
 * will only result in a single rune per pure essence."
 *
 * The 1.5x figure supersedes the 2x "Ourania altar XP" column still printed in the Runecrafting
 * rune table: the Ourania page's own update history records "Changed the Ourania altar XP balancing
 * from 2x XP to 1.5x XP compared to regular rune XP" (Abyssal synapse update).
 *
 * LOCAL APPROXIMATIONS, both stated in reports/runecrafting.md:
 *  - the wiki publishes no rune-selection formula. The only published distribution is the
 *    "Expected output per synapse" sample (81 abyssal runic synapses at level 110 with Ardougne
 *    cloak 2) and it is used here as a fixed weight table at every level. The real altar shifts
 *    towards higher-level runes as the player's level rises; that shift is not published.
 *  - soul runes are normally paid per charge (220), not per essence. The per-essence soul value used
 *    here is 11, which is both the wiki's footnoted per-essence soul rate and the base implied by
 *    the old Ourania column (22 = 2 x 11).
 */
public final class Native950RunecraftingOurania {
    public static final int ALTAR = 26847;
    public static final double XP_MULTIPLIER = 1.5;

    /** {rune item id, weight (published per-synapse average x10), base experience per essence x10}. */
    private static final int[][] RUNES = {
        {556,   30,  50}, {558,  19,  55}, {555,  62,  60}, {557,  92,  65}, {554, 101,  70},
        {559,  124,  75}, {564, 159,  80}, {562, 182,  85}, {9075, 299, 87}, {561, 403,  90},
        {563,  433,  95}, {560, 448, 100}, {565, 240, 105}, {566, 112, 110}, {58450, 248, 155}};
    private static final int TOTAL = total();

    private Native950RunecraftingOurania() { }

    private static int total() { int sum = 0; for (int[] row : RUNES) sum += row[1]; return sum; }

    public static int[][] runes() { return RUNES.clone(); }

    public static double baseExperience(int runeId) {
        for (int[] row : RUNES) if (row[0] == runeId) return row[2] / 10.0;
        return 0;
    }

    /** One rune per essence, drawn from the published distribution; never a multiple. */
    public static Item[] roll(int essence) {
        Map<Integer,Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < essence; i++) {
            int pick = Utils.random(TOTAL), rune = RUNES[RUNES.length - 1][0];
            for (int[] row : RUNES) { if (pick < row[1]) { rune = row[0]; break; } pick -= row[1]; }
            Integer had = counts.get(rune);
            counts.put(rune, had == null ? 1 : had + 1);
        }
        List<Item> items = new ArrayList<>();
        for (Map.Entry<Integer,Integer> entry : counts.entrySet()) items.add(new Item(entry.getKey(), entry.getValue()));
        return items.toArray(new Item[0]);
    }

    /** 1.5x the rune's own per-essence altar experience, summed over everything produced. */
    public static double experience(Item[] produced) {
        double xp = 0;
        for (Item item : produced) xp += baseExperience(item.getId()) * XP_MULTIPLIER * item.getAmount();
        return xp;
    }

    /**
     * Abyssal runic synapse used on the altar (29 Sep 2025): "a random assortment of 250 runes and one string of magical
     * thread per synapse. This requires enough free space for all 15 possible runes from the altar in the backpack."
     * No experience is listed for this use and none is given.
     */
    public static boolean useSynapse(com.rs.game.player.Player p) {
        int free = p.getInventory().getFreeSlots() + 1; // the synapse's own slot
        int needed = p.getInventory().containsItem(Native950RunecraftingProgress.MAGICAL_THREAD, 1) ? 0 : 1;
        for (int[] row : RUNES) if (!p.getInventory().containsItem(row[0], 1)) needed++;
        if (free < needed) { p.sendMessage("You need enough backpack space for every rune the altar can create."); return true; }
        Item[] runes = roll(250);
        Item[] produced = Arrays.copyOf(runes, runes.length + 1);
        produced[runes.length] = new Item(Native950RunecraftingProgress.MAGICAL_THREAD, 1);
        if (!Native950Skilling.exchange(p, new Item[]{new Item(Native950RunecraftingProgress.SYNAPSE, 1)}, produced)) {
            p.sendMessage("You need enough backpack space for every rune the altar can create."); return true;
        }
        p.setNextAnimation(new com.rs.game.Animation(Native950Runecrafting.CRAFT_SEQUENCE));
        p.sendMessage("The altar draws the power out of the synapse, leaving 250 runes and a length of magical thread.");
        return true;
    }

    public static List<Native950ItemCatalog.Entry> itemEntries() {
        List<Native950ItemCatalog.Entry> entries = new ArrayList<>();
        for (int[] row : RUNES) {
            Native950ItemCatalog.Entry entry = Native950Runecrafting.verifiedItem(row[0]);
            if (entry != null) entries.add(entry);
        }
        return entries;
    }

    public static void verifyCacheBindings() {
        for (int[] row : RUNES) {
            if (row[1] <= 0 || row[2] <= 0) throw new IllegalStateException("Invalid Ourania row for " + row[0]);
            if (Native950Runecrafting.verifiedItem(row[0]) == null)
                throw new IllegalStateException("Unverified 950 Ourania rune " + row[0]);
        }
        if (!Native950Runecrafting.verifiedObject(ALTAR)) throw new IllegalStateException("Unverified 950 Ourania altar");
    }
}
