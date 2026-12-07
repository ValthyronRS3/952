package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;

/**
 * Fortitude (curse 31, catalogue row 36, struct 32272), the Seren tanking prayer.
 *
 * <p>Round 2 refused it as having "no published magnitudes". That is <b>refuted</b>: the RS3 wiki's
 * own infobox and prose give every number. "Fortitude ... boosts Defence by 15%, life points by 10
 * plus 10 for each Constitution level in normal mode (1 plus 1 per level in Classic combat mode)
 * capping at a boost of 1,000 life points, boosts hit chance of defensive abilities by 10%, adds +3%
 * damage reduction, doubles base life point regeneration and allows regeneration in combat."
 *
 * <p><b>What this class implements</b>, because this tree has a sink for it:
 * <ul>
 * <li><b>+15% Defence.</b> {@code Native950CombatPrayer.level(player, Skills.DEFENCE)} is the
 *     player's Defence level for the creature's accuracy roll
 *     ({@code Native950MeleeCombat} line "int defence = Rs2CombatFormula.effectiveLevel(...)") and
 *     for both loadouts' armour terms, so the boost is applied there and nowhere else.</li>
 * <li><b>+3% damage reduction.</b> {@code Native950CombatPrayer.incoming} is the one place an
 *     incoming blow is reduced, and the reduction is taken after a protection prayer's half, which
 *     is the order the wiki's own damage-reduction page describes.</li>
 * <li><b>+10% hit chance on Bash and Debilitate.</b> Their native Defence casts consume
 *     {@link #defensiveHitChance}, so the bonus also affects damage potential below 100% accuracy.</li>
 * <li><b>Doubled regeneration and regeneration in combat.</b> The native session owns both in
 *     {@link Native950Vitals}; bank regeneration also honours Fortitude.</li>
 * </ul>
 *
 * <p>The maximum-life-point bonus is additive in {@code Player.getMaxHitpoints()}. Activating the
 * prayer does not heal. Prayer state changes refresh the health display and clamp excess current
 * health only when this bonus falls, leaving unrelated overheal behavior unchanged.
 *
 * <p><b>Granularity, stated.</b> Engine hitpoints are ten life points each, so 3% of a 200
 * life-point blow is 0.6 engine points. The reduction rounds to nearest rather than flooring
 * ({@code (damage * 3 + 50) / 100}), because flooring would make the prayer do nothing at all below
 * 330 life points. That is a local approximation of a percentage the engine's unit cannot carry
 * exactly, and it is the only one here.
 *
 * <p>The exclusions the wiki gives - "Fortitude cannot be used in conjunction with any sap or leech
 * curses, including Turmoil and its variants" - were already correct in {@code Prayer}: curse 31 sits
 * in the Turmoil group and its {@code usePrayer} branch closes the sap, leech and Turmoil groups.
 * Its 0.2 s drain and its inherited Turmoil activation effect (the wiki gives it {@code anim =
 * Turmoil.gif} and {@code sfx = Turmoil.ogg}) were already correct too.
 */
public final class Native950Fortitude {

    /** Engine curse number, as {@code Native950PrayerSlots.CURSES} maps catalogue row 36. */
    public static final int FORTITUDE = 31;
    /** "+15% Defence". */
    public static final int DEFENCE_PERCENT = 15;
    /** "+3% damage reduction". */
    public static final int DAMAGE_REDUCTION_PERCENT = 3;
    private static final String MAXIMUM_BONUS = "native950.prayer.fortitude.maximum";

    private Native950Fortitude() { }

    /** True when {@code player} is a native character with Fortitude on and prayer points left. */
    public static boolean active(Player player) {
        if (player == null || !player.isNative950()) return false;
        Prayer prayer = player.getPrayer();
        return prayer != null && prayer.isAncientCurses() && prayer.getPrayerpoints() > 0
                && prayer.hasPrayersOn() && prayer.usingPrayer(1, FORTITUDE);
    }

    /** {@code level} raised by 15% while Fortitude is on. Pure; {@code level} is already prayer-boosted. */
    public static int defence(Player player, int level) {
        return active(player) ? boostedDefence(level) : level;
    }

    /** Wiki Fortitude (revision 36966520): Bash and Debilitate gain 10% hit chance, capped at 100%. */
    static double defensiveHitChance(Player player, double chance) {
        return Math.max(0,Math.min(1,chance*(active(player)?1.1:1)));
    }

    /** Wiki Fortitude revision 36966520: 10 + 10 LP per Constitution level, capped at 1,000 LP. */
    public static int maxHitpointsBonus(Player player) {
        return active(player)?Math.min(100,1+Math.max(0,player.getSkills().getLevelForXp(Skills.HITPOINTS))):0;
    }

    /** Called after prayer toggles/drain; removing a maximum bonus is neither damage nor healing. */
    public static void refreshMaximum(Player player) {
        if(player==null||!player.isNative950())return;
        Object old=player.getTemporaryAttributtes().get(MAXIMUM_BONUS);
        int previous=old instanceof Integer?(Integer)old:0;
        int current=maxHitpointsBonus(player);
        if(previous==current)return;
        player.getTemporaryAttributtes().put(MAXIMUM_BONUS,current);
        if(previous>current&&!player.isDead()&&player.getHitpoints()>player.getMaxHitpoints())
            player.setHitpoints(Math.max(1,player.getMaxHitpoints()));
        player.addHitBars();player.refreshHitPoints();
    }

    /** The +15% itself, so a test can state the arithmetic without a Player. */
    public static int boostedDefence(int level) {
        if (level <= 0) return level;
        return level + level * DEFENCE_PERCENT / 100;
    }

    /** {@code damage} after Fortitude's 3% reduction; unchanged when it is off. */
    public static int reduce(Player player, int damage) {
        return active(player) ? reduced(damage) : damage;
    }

    /** The reduction itself, rounded to nearest engine hitpoint; never below zero. */
    public static int reduced(int damage) {
        if (damage <= 0) return Math.max(0, damage);
        return Math.max(0, damage - (damage * DAMAGE_REDUCTION_PERCENT + 50) / 100);
    }
}
