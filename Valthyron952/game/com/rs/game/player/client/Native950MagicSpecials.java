package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11 magic: the standard book's three special combat spells, autocast by the Magic basic attack once their own
 * requirement holds (RuneScape Wiki):
 * <ul>
 *   <li><i>Slayer Dart</i> (50; 3 air 1 death): "It may only be cast if a slayer's staff, a staff of light, a staff of darkness,
 *       or an abyssal wand and orb are equipped. Level 55 Slayer is required if players are using the slayer's staff."</li>
 *   <li><i>Storm of Armadyl</i> (77; 1 Armadyl rune): "Casting it requires completion of Ritual of the Mahjarrat" (enforced
 *       once the quest is native).</li>
 *   <li><i>Crumble Undead</i> (78; 4 air 4 earth 1 time rune, autocast yes): "Base damage is increased by 30% against undead"
 *       - the undead bonus is NOT modelled (no cache flag for the wiki's "Susceptible to undead slayer" category); it casts
 *       as a plain tier-78 earth spell.</li>
 * </ul>
 * Damage, runes (incl. the time rune) and experience are the ordinary magic basic attack's.
 */
public final class Native950MagicSpecials {
    private Native950MagicSpecials() { }
    public static final int SLAYER_DART = 14767, STORM_OF_ARMADYL = 14790, CRUMBLE_UNDEAD = 51273;
    /** Slayer's staff; Staff of light (tradeable, lent, and the four Stealing Creation copies); Staff of darkness. */
    static final int SLAYERS_STAFF = 4170;
    static final int[] DART_STAVES = {4170, 15486, 15502, 22207, 22209, 22211, 22213, 34155};
    static final int[] ABYSSAL_WAND = {30825, 30827}, ABYSSAL_ORB = {30828, 30830};

    public static boolean special(Native950Magic.Spell spell) {
        return spell != null && spell.book == Native950MagicBooks.STANDARD
                && (spell.struct == SLAYER_DART || spell.struct == STORM_OF_ARMADYL || spell.struct == CRUMBLE_UNDEAD);
    }
    private static boolean in(int id, int[] ids) { for (int i : ids) if (i == id) return true; return false; }

    /** Null when the special may be cast now; otherwise the refusal. Non-special spells always pass. */
    public static String refusal(Player p, Native950Magic.Spell spell) {
        if (!special(spell) || p == null) return null;
        if (spell.struct == SLAYER_DART) {
            int weapon = p.getEquipment().getWeaponId(), shield = p.getEquipment().getShieldId();
            boolean staff = in(weapon, DART_STAVES), abyssal = in(weapon, ABYSSAL_WAND) && in(shield, ABYSSAL_ORB);
            if (!staff && !abyssal)
                return "You need a slayer's staff, a staff of light, a staff of darkness, or an abyssal wand and orb to cast Slayer Dart.";
            if (weapon == SLAYERS_STAFF && p.getSkills().getLevel(Skills.SLAYER) < 55)
                return "You need a Slayer level of 55 to cast Slayer Dart with a slayer's staff.";
            return null;
        }
        if (spell.struct == STORM_OF_ARMADYL) return Native950HousingPortals.questRefusal(p, "Ritual of the Mahjarrat");
        return null;
    }

    /** The ability-book click on a special row (Native950MagicBooks.click): select it as the basic-attack spell. */
    static boolean select(Player p, Native950Magic.Spell spell) {
        if (p.getSkills().getLevel(Skills.MAGIC) < spell.level) { p.sendMessage("You need a Magic level of " + spell.level + " to cast " + spell.name + "."); return false; }
        String refusal = refusal(p, spell);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        Native950Magic.setAutocast(p, spell.struct);
        p.sendMessage("Your Magic basic attacks will use " + spell.name + ".");
        return true;
    }
}
