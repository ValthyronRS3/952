package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * Lighting light sources with a tinderbox (wiki: <i>Firemaking#Torches, candles, and lanterns</i>; each lit item's
 * Infobox Recipe in the recipe Bucket gives the Firemaking level and 0 experience; the item ids come from each
 * page's infobox). The unlit item's cached backpack "Light" option swaps it for the lit item; no experience is
 * given ("Players cannot receive experience by lighting a lantern").
 *
 * <p>SKILLS15: the lit item's cached "Extinguish" option swaps it back for the unlit item of the same verified pair (Oil
 * lantern: "can be extinguished to return it to the unlit state"; Transcript:Oil lantern - removes oil lantern, receives
 * oil lantern (oil), "You extinguish the lantern."). Only that transcribed line is sent, and only for the oil lantern; the
 * other sources' wording is not transcribed, so they swap silently. Not modelled: the dark-area refusal ("Extinguishing
 * the lantern would leave you without a light source." - no dark-area system is native), the oil lantern's burning out,
 * lighting in the Abandoned Mine with dry sticks, and the light-source brightness system itself.
 */
public final class Native950LightSources {
    /** {unlit, lit, Firemaking level}, each verified against the 950 cache name and the "Light" option before use. */
    static final int[][] SOURCES = {
            {36, 33, 1},      // White candle -> White candle (lit)
            {38, 32, 1},      // Black candle -> Black candle (lit)
            {596, 594, 1},    // Unlit torch -> Lit torch
            {4529, 4531, 4},  // Candle lantern (white) -> (lit white)
            {4532, 4534, 4},  // Candle lantern (black) -> (lit black)
            {4522, 4524, 12}, // Oil lamp (oil) -> Oil lamp
            {4537, 4539, 26}, // Oil lantern (oil) -> Oil lantern
            {7051, 7053, 33}, // Unlit bug lantern -> Lit bug lantern
            {4548, 4550, 49}, // Bullseye lantern (oil) -> Bullseye lantern (lit)
            {4701, 4702, 49}, // Sapphire lantern (oil) -> Sapphire lantern (lit)
            {9064, 9065, 49}, // Emerald lantern -> Emerald lantern (lit)
            {5014, 5013, 65}, // Mining helmet -> Mining helmet (lit)
    };
    static final String[][] NAMES = {
            {"White candle", "White candle (lit)"}, {"Black candle", "Black candle (lit)"}, {"Unlit torch", "Lit torch"},
            {"Candle lantern", "Candle lantern"}, {"Candle lantern", "Candle lantern"}, {"Oil lamp (oil)", "Oil lamp"},
            {"Oil lantern (oil)", "Oil lantern"}, {"Unlit bug lantern", "Lit bug lantern"},
            {"Bullseye lantern", "Bullseye lantern"}, {"Sapphire lantern", "Sapphire lantern"},
            {"Emerald lantern", "Emerald lantern"}, {"Mining helmet", "Mining helmet"}};

    private Native950LightSources() { }

    /** The row for an unlit source whose cache identity still matches, or null. */
    static int[] row(int unlit) {
        for (int i = 0; i < SOURCES.length; i++) {
            if (SOURCES[i][0] != unlit) continue;
            try {
                ItemDefinitions off = ItemDefinitions.getItemDefinitions(SOURCES[i][0]), on = ItemDefinitions.getItemDefinitions(SOURCES[i][1]);
                if (off == null || on == null || !NAMES[i][0].equals(off.getName()) || !NAMES[i][1].equals(on.getName())) return null;
                boolean light = false, extinguish = false;
                if (off.inventoryOptions != null) for (String o : off.inventoryOptions) light |= "Light".equalsIgnoreCase(o);
                if (on.inventoryOptions != null) for (String o : on.inventoryOptions) extinguish |= "Extinguish".equalsIgnoreCase(o);
                return light && extinguish ? SOURCES[i] : null;
            } catch (RuntimeException unavailable) { return null; }
        }
        return null;
    }

    public static boolean handles(int itemId, String option) {
        return "Light".equalsIgnoreCase(option) && row(itemId) != null || "Extinguish".equalsIgnoreCase(option) && litRow(itemId) != null;
    }
    /** The verified row whose lit item is {@code lit}, or null. */
    static int[] litRow(int lit) {
        for (int[] source : SOURCES) if (source[1] == lit) return row(source[0]);
        return null;
    }
    /** SKILLS15: one entry for both cached options. */
    public static boolean item(Player p, int slot, int itemId, String option) {
        return "Extinguish".equalsIgnoreCase(option) ? extinguish(p, slot, itemId) : light(p, slot, itemId);
    }
    public static boolean extinguish(Player p, int slot, int itemId) {
        int[] row = litRow(itemId);
        if (p == null || row == null) return false;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return true;
        if (Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[]{new Item(row[0], 1)}) && itemId == 4539)
            p.getPackets().sendGameMessage("You extinguish the lantern.");
        return true;
    }

    public static boolean light(Player p, int slot, int itemId) {
        int[] row = row(itemId);
        if (p == null || row == null) return false;
        if (Native950QSeaSlug.dampTinderbox(p, itemId)) return true; // QUESTS10 sea-slug: "Your tinderbox is damp from the sea crossing" on the Fishing Platform
        if (!p.getInventory().containsItem(590, 1) && !Native950Toolbelt.has(p, 590)) {
            p.getPackets().sendGameMessage("You need a tinderbox to light this.");
            return true;
        }
        if (p.getSkills().getLevel(Skills.FIREMAKING) < row[2]) {
            p.getPackets().sendGameMessage("You need a Firemaking level of " + row[2] + " to light this.");
            return true;
        }
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return true;
        if (Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[]{new Item(row[1], 1)})) {
            p.getPackets().sendGameMessage("You light the " + NAMES[indexOf(row)][0].toLowerCase() + ".");
            if (itemId == 4548) Native950LeaguesGlobal.lantern(p);
        }
        return true;
    }
    private static int indexOf(int[] row) {
        for (int i = 0; i < SOURCES.length; i++) if (SOURCES[i] == row) return i;
        return 0;
    }
}
