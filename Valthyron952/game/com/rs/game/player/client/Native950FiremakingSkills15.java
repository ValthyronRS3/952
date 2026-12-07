package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * SKILLS15 firemaking: small rules that sit beside the original actions, each with its evidence.
 *
 * <ul>
 *   <li><b>Pyro-matic lighting sequence 30200</b> (INFERRED): the 950 sequence 30200 is the tinderbox lighting sequence 16700
 *   frame for frame (43 frames, 900 ms, the same frame sounds 9763 on frames 15 and 22) with the held model 39651 in the
 *   left hand instead of the tinderbox 590; 39651 is the unnamed item between Pyro-matic (uncharged) 39650 and the
 *   Hammer-tron 39652, i.e. the device's held model (scan of every sequence's hand items). Lighting with a wielded
 *   pyro-matic (39648-39650) plays it; every other tinderbox source keeps 16700. Preview: {@code ;;anim 30200}.</li>
 *   <li><b>Prifddinas bonfire log saving</b>: <i>Bonfire</i> - "Bonfire (Tower of Voices) has a small chance to save logs
 *   burned", "Bonfire (Max Guild) has a small chance to save logs burned"; <i>Pay-to-play Firemaking training</i> - "Both
 *   bonfires located in Prifddinas have the added benefit of providing a chance to save logs"; 3 February 2025 patch -
 *   "Players will now receive XP when saving a log at a portable brazier or the Prifddinas bonfire". The chance is not
 *   published: {@code // APPROX (wiki silent)} {@link #PRIFDDINAS_SAVE_PERCENT} = the portable brazier's published 10 %,
 *   without the brooch doubling (documented for the brazier only). No message is sent (none is transcribed).</li>
 * </ul>
 */
public final class Native950FiremakingSkills15 {
    public static final int TINDERBOX_SEQUENCE = 16700, PYROMATIC_SEQUENCE = 30200;
    public static final int[] PYROMATICS = {39648, 39649, 39650};
    /** Tower of Voices 110269/110270 and Max Guild 110271/110272 (Bonfire (Tower of Voices) / (Max Guild) object maps). */
    public static final int[] PRIFDDINAS_BONFIRES = {110269, 110270, 110271, 110272};
    public static final int PRIFDDINAS_SAVE_PERCENT = 10;
    private static final String PINS = "/native950/firemaking-skills15-950.properties";

    private Native950FiremakingSkills15() { }

    /** Every identity in firemaking-skills15-950.properties matches the running cache. */
    public static boolean pinned() {
        try { Native950QuestPinFile.verify(PINS); return true; } catch (RuntimeException refused) { return false; }
    }

    /** 30200 while a pyro-matic is wielded, else the tinderbox sequence 16700. */
    public static int lightingSequence(Player p) {
        Item weapon = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(3);
        if (weapon != null && pinned()) for (int id : PYROMATICS) if (weapon.getId() == id) return PYROMATIC_SEQUENCE;
        return TINDERBOX_SEQUENCE;
    }

    public static boolean prifddinasBonfire(WorldObject object) {
        if (object == null || !Native950FiremakingCatalog.isPermanentBonfire(object)) return false;
        for (int id : PRIFDDINAS_BONFIRES) if (object.getId() == id) return true;
        return false;
    }
    /** {@code roll} is 0..99. */
    public static boolean prifddinasSavesLog(WorldObject object, int roll) {
        return prifddinasBonfire(object) && roll < PRIFDDINAS_SAVE_PERCENT;
    }
}
