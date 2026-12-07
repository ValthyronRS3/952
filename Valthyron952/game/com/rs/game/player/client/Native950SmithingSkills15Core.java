package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/**
 * SKILLS15 Smithing: the Orthen furnace core's Smithing effects and the amulet of the expert (RS3 wiki "Orthen furnace core",
 * "Furnace Core", "Amulet of the expert", fetched 4 Oct 2026).
 * <ul>
 *   <li><b>Superheat Form</b> "does not drain prayer points" while the core (50806, off-hand) is worn - one predicate read by
 *       {@link Native950PrayerForms#freeDrain} (marked insertion). APPROX: the wiki adds "the furnace core must be equipped
 *       before activating the prayer"; here the core only has to be worn while the curse is active.</li>
 *   <li><b>Furnace Core</b> buff (struct 44878, "Firemaking and Smithing experience is increased by 5%"): "If the Breakdown perk
 *       activates, the player gains the Furnace Core status effect ... lasts for 5 minutes, and can be refreshed up to 5 minutes
 *       by triggering the perk again". Granted from the Breakdown hook in Native950InventionSkillDevices.smithed (marked
 *       insertion); read by {@link Native950SmithingBoosts#experience} for Smithing. Firemaking (Pyromaniac and its 5%) is the
 *       Firemaking agent's: {@link #grant} / {@link #active} are public for it (REQUEST in status/smithing.md).</li>
 *   <li><b>Amulet of the expert</b> (59233 new / 59235 used, neck): "While upgrading certain types of equipment, the amulet will
 *       consume one charge per action and grant 20% extra progress (rounded down)" - burial equipment for Smithing; "If the
 *       Tinker perk activates ... the amulet's increase will be applied first and then doubled by the perk"; 250 charges ("When
 *       new, the amulet has 250 charges"); the first charge turns it into the used form. APPROX (wiki silent): at 0 charges the
 *       amulet is removed with a message.</li>
 * </ul>
 */
public final class Native950SmithingSkills15Core {
    private Native950SmithingSkills15Core() { }
    public static final int ORTHEN = 50806, BUFF = 44878, AMULET_NEW = 59233, AMULET = 59235, AMULET_CHARGES = 250;
    /** "lasts for 5 minutes": 500 ticks. */
    static final int BUFF_TICKS = 500;
    private static final Object KEY = new Object();

    // ------------------------------------------------------------------ Orthen furnace core
    public static boolean worn(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        Item off = p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        return off != null && off.getId() == ORTHEN && "Orthen furnace core".equals(name(ORTHEN));
    }
    static String name(int id) { try { return ItemDefinitions.getItemDefinitions(id).getName(); } catch (RuntimeException e) { return null; } }

    /** Expiry of the Furnace Core buff on the player's ability clock, or 0. */
    static long expiry(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof Long ? (Long) v : 0L; }
    /** True while the Furnace Core buff runs. */
    public static boolean active(Player p) { return p != null && expiry(p) > Native950Abilities.clock(p); }
    /** Grants or refreshes the buff (only with the core worn) and shows it on the buff bar. */
    public static boolean grant(Player p) {
        if (!worn(p)) return false;
        long until = Native950Abilities.clock(p) + BUFF_TICKS;
        p.getTemporaryAttributtes().put(KEY, until);
        try { Native950BuffBar.driveBoss(BUFF); Native950BuffBar.until(p, BUFF, until); } catch (RuntimeException unavailable) { }
        return true;
    }
    /** Breakdown hook (smithing): the Orthen core turns a Breakdown activation into the Furnace Core buff. */
    public static void breakdown(Player p) { grant(p); }
    /** Percent added to Smithing experience by the buff (5 while active). */
    static int percent(Player p) { return active(p) ? 5 : 0; }

    // ------------------------------------------------------------------ amulet of the expert
    static Item amulet(Player p) {
        if (p == null || p.getEquipment() == null) return null;
        Item neck = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        return neck != null && (neck.getId() == AMULET_NEW || neck.getId() == AMULET) ? neck : null;
    }
    /** Charges left on the worn amulet (a new amulet has 250). */
    static int charges(Item amulet) { return amulet == null ? 0 : amulet.getId() == AMULET_NEW ? AMULET_CHARGES : Math.max(0, Math.min(AMULET_CHARGES, amulet.getCharges())); }
    /** Burial progress with the amulet: +20% rounded down, one charge per strike. {@code gain} is the strike's progress before Tinker. */
    static int expert(Player p, Native950SmithingProject project, int gain) {
        if (project == null || gain <= 0) return gain;
        Native950SmithingAssets.Row row = Native950Smithing.row(project.productId);
        if (row == null || !row.burial) return gain;
        Item amulet = amulet(p);
        int left = charges(amulet);
        if (left <= 0) return gain;
        left--;
        if (amulet.getId() == AMULET_NEW) {
            Item used = new Item(AMULET, 1); used.setCharges(left);
            p.getEquipment().getItems().set(Equipment.SLOT_AMULET, used);
        } else if (left > 0) { amulet.setCharges(0); amulet.setCharges(left); }
        else { p.getEquipment().getItems().set(Equipment.SLOT_AMULET, null); p.sendMessage("Your amulet of the expert has run out of charges and crumbles to dust."); } // APPROX text
        p.getEquipment().refresh(Equipment.SLOT_AMULET);
        return gain + gain / 5;
    }
}
