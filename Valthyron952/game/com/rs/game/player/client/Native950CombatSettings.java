package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * The player's combat experience selection and auto-retaliate switch, as one saved byte.
 *
 * <p>Retail exposes these in Settings - Gameplay - Combat &amp; Action Bar - Combat XP, with one
 * checkbox per melee skill and the rule that the last selected skill cannot be cleared (Settings,
 * 18 July 2016 patch; Attack/Strength/Defence, Combat). That interface is not bound on this
 * client, so the same state is driven by {@code ;;nxt combatxp ...} and {@code ;;nxt retaliate ...}
 * and stored with the rest of the native skill progress instead of being reset every login.</p>
 *
 * <p>Layout: bit 0 Attack experience, bit 1 Strength experience, bit 2 Defence experience,
 * bit 3 auto-retaliate, bit 4 Ranged experience, bit 5 Ranged-Defence experience. Everything above
 * bit 5 is ignored on decode, and a version-5 save written before the Ranged bits existed decodes
 * as "both Ranged entries selected", which is retail's default.</p>
 */
public final class Native950CombatSettings {
    public static final int ATTACK_XP = 1, STRENGTH_XP = 2, DEFENCE_XP = 4, AUTO_RETALIATE = 8,
            RANGED_XP = 16, RANGED_DEFENCE_XP = 32;
    private static final int MELEE_MASK = ATTACK_XP | STRENGTH_XP | DEFENCE_XP;
    private static final int RANGED_MASK = RANGED_XP | RANGED_DEFENCE_XP;
    /** Versions 1-4 of the save carry no byte: every skill selected and auto-retaliate on. */
    public static final int DEFAULT = MELEE_MASK | AUTO_RETALIATE | RANGED_MASK;

    private Native950CombatSettings() { }

    /** Keeps only the six known bits and never lets either experience selection become empty. */
    public static int validate(int bits) {
        int value = bits & (MELEE_MASK | AUTO_RETALIATE | RANGED_MASK);
        if ((value & MELEE_MASK) == 0) value |= MELEE_MASK;
        if ((value & RANGED_MASK) == 0) value |= RANGED_MASK;
        return value;
    }

    public static int snapshot(Player player) {
        if (player == null) return DEFAULT;
        boolean[] selected = player.getCombatDefinitions().getMeleeCombatExperienceGain();
        int bits = 0;
        for (int i = 0; i < selected.length && i < 3; i++) if (selected[i]) bits |= 1 << i;
        boolean[] ranged = player.getCombatDefinitions().getRangedCombatExperienceGain();
        for (int i = 0; i < ranged.length && i < 2; i++) if (ranged[i]) bits |= RANGED_XP << i;
        if (player.getCombatDefinitions().isAutoRetaliate()) bits |= AUTO_RETALIATE;
        return validate(bits);
    }

    public static void restore(Player player, int bits) {
        if (player == null) return;
        int value = validate(bits);
        boolean[] selected = player.getCombatDefinitions().getMeleeCombatExperienceGain();
        for (int i = 0; i < selected.length && i < 3; i++) selected[i] = (value & (1 << i)) != 0;
        boolean[] ranged = player.getCombatDefinitions().getRangedCombatExperienceGain();
        for (int i = 0; i < ranged.length && i < 2; i++) ranged[i] = (value & (RANGED_XP << i)) != 0;
        player.getCombatDefinitions().setAutoRetaliate((value & AUTO_RETALIATE) != 0);
    }

    /** Selects exactly the named combat skills; "all" restores every default entry. */
    public static String select(Player player, String... skills) {
        if (player == null || skills == null || skills.length == 0) return "Usage: ;;nxt combatxp attack|strength|defence|ranged|rangeddefence|all";
        int bits = 0;
        boolean touchedMelee = false, touchedRanged = false;
        for (String skill : skills) {
            if (skill == null) continue;
            String name = skill.trim().toLowerCase(java.util.Locale.ROOT);
            if ("all".equals(name)) { bits |= MELEE_MASK | RANGED_MASK; touchedMelee = true; touchedRanged = true; }
            else if ("attack".equals(name)) { bits |= ATTACK_XP; touchedMelee = true; }
            else if ("strength".equals(name)) { bits |= STRENGTH_XP; touchedMelee = true; }
            else if ("defence".equals(name) || "defense".equals(name)) { bits |= DEFENCE_XP; touchedMelee = true; }
            else if ("ranged".equals(name) || "range".equals(name)) { bits |= RANGED_XP; touchedRanged = true; }
            else if ("rangeddefence".equals(name) || "rangeddefense".equals(name)) { bits |= RANGED_DEFENCE_XP; touchedRanged = true; }
            else return "Unknown combat experience skill: " + skill;
        }
        if (bits == 0) return "Select at least one of attack, strength, defence, ranged or rangeddefence.";
        // A selection that names only one class leaves the other class's entries untouched.
        int current = snapshot(player);
        if (!touchedMelee) bits |= current & MELEE_MASK;
        if (!touchedRanged) bits |= current & RANGED_MASK;
        restore(player, bits | (player.getCombatDefinitions().isAutoRetaliate() ? AUTO_RETALIATE : 0));
        return describe(player);
    }

    public static String setAutoRetaliate(Player player, boolean enabled) {
        if (player == null) return "No player.";
        player.getCombatDefinitions().setAutoRetaliate(enabled);
        return describe(player);
    }

    public static String describe(Player player) {
        StringBuilder out = new StringBuilder("Combat XP: ");
        boolean[] selected = player.getCombatDefinitions().getMeleeCombatExperienceGain();
        boolean first = true;
        for (int i = 0; i < selected.length && i < 3; i++) {
            if (!selected[i]) continue;
            if (!first) out.append(", ");
            out.append(Skills.SKILL_NAME[i == 0 ? Skills.ATTACK : i == 1 ? Skills.STRENGTH : Skills.DEFENCE]);
            first = false;
        }
        out.append("; Ranged XP: ");
        boolean[] ranged = player.getCombatDefinitions().getRangedCombatExperienceGain();
        first = true;
        for (int i = 0; i < ranged.length && i < 2; i++) {
            if (!ranged[i]) continue;
            if (!first) out.append(", ");
            out.append(Skills.SKILL_NAME[i == 0 ? Skills.RANGE : Skills.DEFENCE]);
            first = false;
        }
        out.append("; Constitution always shares the kill; auto-retaliate ")
                .append(player.getCombatDefinitions().isAutoRetaliate() ? "on" : "off").append('.');
        return out.toString();
    }
}
