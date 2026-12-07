package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS11P2 summoning: familiar abilities used through the Interact menu or by using an item on the familiar.
 * <ul>
 * <li>[[Geyser titan]]: "When spoken with, the familiar grants a 1 + 3% (rounded down) Ranged level boost".
 * [[Compost mound]]: "Through the interact menu, boosts the Farming level by 1 + 2%". [[Stranger plant]]: "can boost the
 * Farming level by 1 + 4% ... must be activated by interacting with the familiar and requesting the boost ... The player
 * cannot get another effective boost ... while the Farming level is boosted above its base level ... 'Your stat cannot be
 * boosted this way right now.'" APPROX: the boost wears off with the engine's normal stat restore (the geyser page's "2-3
 * minutes" has no fixed figure).</li>
 * <li>[[Bunyip]]: "Use raw fish on the familiar to transmute them into a random quantity of water runes ... The maximum amount
 * it can give is equal to the healing amount of the cooked version of the fish divided by one hundred ... cannot use this
 * feature with the leaping trout, leaping salmon, leaping sturgeon, or any of the raw fish from the Arc ... raw crayfish,
 * slimy eel and raw great white shark ... raw desert sole, raw catfish or raw beltfish". APPROX: 1 to the maximum,
 * uniformly (the page gives only the range). Water rune = item 555 (dumps/items.txt).</li>
 * </ul>
 */
public final class Native950FamiliarInteractions {
    private Native950FamiliarInteractions() { }
    static final int GEYSER_TITAN = 12786, COMPOST_MOUND = 12091, STRANGER_PLANT = 12045, BUNYIP = 12029, WATER_RUNE = 555;
    static final Set<String> NO_RUNES = new HashSet<>(Arrays.asList("leaping trout", "leaping salmon", "leaping sturgeon",
            "raw crayfish", "slimy eel", "raw great white shark", "raw desert sole", "raw catfish", "raw beltfish"));

    /** {skill, percent} of the familiar's interact boost, or null. */
    static int[] boost(int pouch) {
        switch (pouch) {
            case GEYSER_TITAN: return new int[]{Skills.RANGE, 3};
            case COMPOST_MOUND: return new int[]{Skills.FARMING, 2};
            case STRANGER_PLANT: return new int[]{Skills.FARMING, 4};
            default: return null;
        }
    }
    static boolean hasBoost(Player p) { Native950Familiars.Profile f = Native950Familiars.active(p); return f != null && boost(f.pouchId) != null; }

    static String requestBoost(Player p) {
        Native950Familiars.Profile f = Native950Familiars.active(p);
        int[] b = f == null ? null : boost(f.pouchId);
        if (b == null) return "Your familiar has no boost to give.";
        int base = p.getSkills().getLevelForXp(b[0]);
        if (p.getSkills().getLevel(b[0]) > base) return "Your stat cannot be boosted this way right now.";
        int boosted = Native950LeagueRelics.familiarSkillBoost(p, base, b[1]);
        p.getSkills().set(b[0], boosted);
        return "Your " + f.name.toLowerCase(Locale.ROOT) + " boosts your " + Skills.SKILL_NAME[b[0]] + " level to " + boosted + ".";
    }

    /** The most water runes one raw fish can give (0 = not accepted). */
    static int maxRunes(int rawId) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(rawId);
        if (d == null || d.name == null || d.isNoted()) return 0;
        String name = d.name.toLowerCase(Locale.ROOT);
        if (NO_RUNES.contains(name) || !(name.startsWith("raw ") || name.startsWith("leaping "))) return 0;
        for (Native950CookingTable.Row row : Native950CookingTable.forRaw(rawId)) {
            Native950CookingFood.Row food = Native950CookingFood.row(row.product);
            if (food == null) continue;
            int lp = food.healLp > 0 ? food.healLp : food.capLp;
            return Math.max(1, lp / 100);
        }
        return 0;
    }

    /** Item used on the player's own familiar: true when this class handled it. */
    static boolean itemOnFamiliar(Player p, Native950Familiars.Profile f, int slot, int id) {
        if (f.pouchId != BUNYIP || Native950FamiliarSpecials.isScroll(id)) return false;
        int max = maxRunes(id);
        if (max == 0) return false;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || !Native950Familiars.ordinary(held)) { p.sendMessage("That fish has changed."); return true; }
        int runes = 1 + Native950FamiliarSpecialMoves.rolls.applyAsInt(max);
        runes = Math.min(runes, max);
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[]{new Item(WATER_RUNE, runes)})) { p.sendMessage("You have no room for the water runes."); return true; }
        p.sendMessage("Your bunyip transmutes the fish into " + runes + " water rune" + (runes == 1 ? "" : "s") + ".");
        return true;
    }
}
