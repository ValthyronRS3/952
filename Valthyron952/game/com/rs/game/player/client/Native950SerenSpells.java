package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 magic: the Seren combat spells' own effects that this engine can carry.
 * RuneScape Wiki <i>Emerald Aurora</i> (read 29 Sep 2026): "Successful attacks using it provide a buff granting 1% damage
 * reduction to the caster, which stacks up to 5 times for a total of 5% damage reduction ... 100% chance for the effect to
 * trigger when cast as an auto-attack. If this spell is used with an ability, it only has a 10% chance, or a 20% chance if
 * the caster has Light Form active"; "lasts for 80 ticks. Each stack has its own independent timer. Applying a new stack
 * does not refresh the timers of older stacks."
 * <p>Not built (listed in the report): Opal / Sapphire Aurora act on prisms (no prism spell exists here), Ruby Aurora buffs
 * OTHER players' damage. Exsanguinate's Blood Tithe and Incite Fear's Glacial Embrace / Frost Surge are implemented
 * by Native950RangedMagicAbilityExpansion, where casts, channels, basic damage and Tsunami's cost are resolved.</p>
 */
public final class Native950SerenSpells {
    private Native950SerenSpells() { }
    public static final int EMERALD_AURORA = 32246, LIGHT_FORM = 20;
    public static final int EMERALD_MAX_STACKS = 5, EMERALD_TICKS = 80;
    public static final double EMERALD_PER_STACK = 0.01D, ABILITY_CHANCE = 0.10D, LIGHT_FORM_CHANCE = 0.20D;
    static final String EMERALD = "native950.seren.emerald";

    /** Native950AncientMagicks.afterStrike: a landed Emerald Aurora hit may add one stack. */
    static void afterStrike(Player p, Native950Magic.Spell spell, int actual, boolean ability, double unit) {
        if (p == null || spell == null || spell.struct != EMERALD_AURORA || actual <= 0) return; // "Successful attacks"
        double chance = !ability ? 1D : lightForm(p) ? LIGHT_FORM_CHANCE : ABILITY_CHANCE;
        if (unit >= chance) return;
        List<Long> stacks = stacks(p);
        // APPROX (wiki silent): at five stacks the oldest gives way to the new one.
        if (stacks.size() >= EMERALD_MAX_STACKS) stacks.remove(0);
        stacks.add(Native950TargetModifiers.now() + EMERALD_TICKS * 600L);
    }
    static boolean lightForm(Player p) {
        try { return p.getPrayer() != null && p.getPrayer().usingPrayer(1, LIGHT_FORM); } catch (RuntimeException unavailable) { return false; }
    }
    @SuppressWarnings("unchecked")
    private static List<Long> stacks(Player p) {
        Object o = p.getTemporaryAttributtes().get(EMERALD);
        if (!(o instanceof List)) p.getTemporaryAttributtes().put(EMERALD, o = new ArrayList<Long>());
        List<Long> list = (List<Long>) o;
        long now = Native950TargetModifiers.now();
        list.removeIf(until -> until <= now);
        return list;
    }
    /** Active Emerald Aurora stacks on the player. */
    public static int emeraldStacks(Player p) { return p == null ? 0 : stacks(p).size(); }

    /** Native950LunarCombat.incoming: 1% less damage taken per active stack (engine units, floored). */
    static int incoming(Player p, int damage) {
        int n = damage <= 0 ? 0 : emeraldStacks(p);
        return n == 0 ? damage : (int) Math.floor(damage * (1D - EMERALD_PER_STACK * n));
    }
}
