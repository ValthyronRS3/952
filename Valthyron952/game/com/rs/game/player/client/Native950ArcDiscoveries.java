package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Player;

/**
 * big8 PASS 2 (arc): the Arc journal's "Mushrooms of the Arc" page (RS3 wiki <i>Arc journal</i>, <i>The Arc/Mushrooms</i>):
 * "While foraging mushroom clusters on Goshima, The Islands That Once Were Turtles, and the Uncharted Isles players can
 * discover different types of mushrooms." The sixteen kinds are the Arc mushroom items 38723-38738 (Goshima: wushroom,
 * immorel, corpsebloom, snufftruffle, buttercap; the Turtles: wushroom, lactarius, paraspore, purple bellow, toastool;
 * uncharted isles: blushroom, honeyfungus, sporcini, inky cap, arc puffball, summertwirl, russula). Each first find is
 * saved (tag 65, one bit per kind) and announced. The title the full page unlocks ("the Fun Guy/Gal") has no native
 * title system to go to and is listed as unbuilt.
 */
final class Native950ArcDiscoveries {
    static final int[] MUSHROOMS = {38723, 38724, 38725, 38726, 38727, 38728, 38729, 38730, 38731, 38732, 38733, 38734, 38735, 38736, 38737, 38738};

    private Native950ArcDiscoveries() { }

    static int mushroomBit(int item) { for (int i = 0; i < MUSHROOMS.length; i++) if (MUSHROOMS[i] == item) return i; return -1; }

    /** A mushroom foraged: records a first find; true when it was new. */
    static boolean mushroom(Player p, int item) {
        int bit = mushroomBit(item);
        if (bit < 0) return false;
        Native950ArcState s = Native950ArcState.get(p);
        if ((s.mushroomsFound & (1 << bit)) != 0) return false;
        s.mushroomsFound |= 1 << bit; s.save(p);
        int found = Integer.bitCount(s.mushroomsFound & 0xFFFF);
        p.sendMessage("You discover a new mushroom for your Arc journal: " + ItemDefinitions.getItemDefinitions(item).getName().toLowerCase()
                + " (" + found + " of " + MUSHROOMS.length + ").");
        if (found == MUSHROOMS.length) p.sendMessage("<col=00ff00>You have discovered every mushroom of the Arc!");
        return true;
    }
}
