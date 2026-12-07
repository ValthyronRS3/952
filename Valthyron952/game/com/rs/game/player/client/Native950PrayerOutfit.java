package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11P2 prayer: the First age outfit (RS3 wiki "First age outfit", fetched 29 Sep 2026) and the Prayer cape's
 * "acts like a first age cape" perk ("Template:Skill cape perks": Prayer).
 *
 * <ul>
 * <li>"Each piece equipped provides a 1% experience boost to Prayer. When all five pieces are worn there is an additional
 *     1% set bonus which gives a total experience boost of 6%." Pieces (ids by name, dumps/items.txt 2721): First age tiara
 *     27587 (or Modified first age tiara 34925), cape 27588, amulet 27589, ring 27590, bracelet 27591.</li>
 * <li>"The Prayer cape may be worn instead of the first age cape and will still contribute towards the set bonus"; the
 *     skill-cape perk template adds "if the player owns one" - both are honoured: a worn Prayer cape (9759/9760, hooded
 *     34254/34255, retro 34560-34563) counts as the cape piece when a first age cape is carried or banked.</li>
 * <li>"The outfit does not boost experience gained praying at newly-constructed God Statues, using urns, or at the
 *     Ectofuntus" - the multiplier is applied only at burying/scattering and altar offerings.</li>
 * <li>Modified first age tiara: "2% chance of saving bones and ashes when buried, scattered or offered on an altar."</li>
 * </ul>
 * APPROX (wiki silent on stacking): the outfit percentage multiplies the XP of the act (base x altar percentage).
 */
public final class Native950PrayerOutfit {
    private Native950PrayerOutfit() { }

    public static final int TIARA = 27587, MODIFIED_TIARA = 34925, CAPE = 27588, AMULET = 27589, RING = 27590, BRACELET = 27591;
    static final int[] PRAYER_CAPES = { 9759, 9760, 34254, 34255, 34560, 34561, 34562, 34563 };
    public static final int TIARA_SAVE_PERCENT = 2;
    static DoubleSupplier roll = () -> ThreadLocalRandom.current().nextDouble();

    static boolean worn(Player p, int id) {
        return p != null && p.getEquipment() != null && p.getEquipment().getItems() != null
                && p.getEquipment().getItems().containsOne(new Item(id, 1));
    }

    static boolean ownsCape(Player p) {
        if (worn(p, CAPE)) return true;
        try {
            if (p.getInventory().items.getNumberOf(CAPE) > 0) return true;
            return p.getBank() != null && p.getBank().getNumberOf(CAPE) > 0;
        } catch (RuntimeException unavailable) { return false; }
    }

    static boolean prayerCapeWorn(Player p) {
        for (int id : PRAYER_CAPES) if (worn(p, id)) return true;
        return false;
    }

    /** Pieces worn (0-5), the Prayer cape standing in for an owned first age cape. */
    public static int pieces(Player p) {
        if (p == null) return 0;
        int n = 0;
        if (worn(p, TIARA) || worn(p, MODIFIED_TIARA)) n++;
        if (worn(p, CAPE) || (prayerCapeWorn(p) && ownsCape(p))) n++;
        if (worn(p, AMULET)) n++;
        if (worn(p, RING)) n++;
        if (worn(p, BRACELET)) n++;
        return n;
    }

    /** 1% per piece, +1% with all five = 6%. */
    public static int percent(Player p) { int n = pieces(p); return n + (n == 5 ? 1 : 0); }

    public static double multiplier(Player p) { return 1 + percent(p) / 100.0; }

    /** The modified tiara's 2% save roll. */
    public static boolean tiaraSaves(Player p) {
        return worn(p, MODIFIED_TIARA) && roll.getAsDouble() * 100.0 < TIARA_SAVE_PERCENT;
    }
}
