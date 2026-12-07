package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;

/**
 * Eclipsed Soul (normal prayer 26, catalogue row 26, struct 50228), the one Necromancy-era prayer
 * round 2 had to leave with no effect at all.
 *
 * <p>Round 2's reason was "the native combat layer has no critical-strike concept to hang either
 * [effect] on". It has one now: the abilities rounds gave {@code Native950OffensiveAbilities} a real
 * critical strike - a per-hit chance (0.10, or 0.35 for the hit Fury has marked) and
 * {@code criticalMultiplier(strength)} applied inside {@code hit(...)} - so both halves of this
 * prayer are expressible against a system this tree owns rather than invented.
 *
 * <p>RS3 wiki ("Eclipsed Soul"), quoted exactly: the prayer "increases critical strike chance by 4%
 * and heals the player for 1% of their max life points every 0.6 seconds for six seconds (resulting
 * in 10% life points healed over time) any time they critically strike." Also: "The healing effect
 * does not stack, but its duration can be refreshed back to six seconds by a critical strike while
 * it is active. The heal hitsplats from the Eclipsed Soul prayer will not appear whenever the player
 * is at or above 100% life points, and the duration of its healing effect will continue to count
 * down. Turning off the Eclipsed Soul prayer while its healing effect is active will not stop its
 * healing effect".
 *
 * <p>Every one of those clauses is implemented literally: 0.6 seconds is one 600 ms game tick, so
 * the effect is ten ticks; {@link #criticalStrike} refreshes rather than stacks; {@link #tick}
 * counts down whatever the prayer is doing and heals nothing at full life points while still
 * counting; and the prayer being switched off does not clear the timer.
 *
 * <p><b>Rounding.</b> Engine hitpoints are ten life points ({@code getMaxHitpoints()} is
 * ten times the Constitution level), so 1% of a 9,900 life-point pool is 9.9 engine points and a
 * per-tick floor would quietly heal 9% instead of 10%. Fractional healing carries between
 * pulses, including when another critical refreshes the duration; it totals {@code max/10}
 * over ten pulses at a constant maximum.
 *
 * <p>The paired cache's struct 50228 declares a timed overhead-prayer buff. Scripts 4252 and
 * 11073 write and read its exact timer variable; the timer is visible only while the prayer is
 * active, although healing continues after the prayer is switched off (Wiki revision 37171974).
 */
public final class Native950EclipsedSoul {

    /** "increases critical strike chance by 4%". */
    public static final double CRITICAL_BONUS = 0.04;
    /** "every 0.6 seconds for six seconds": ten 600 ms ticks. */
    public static final int HEAL_TICKS = 10;
    /** "1% of their max life points" per payout. */
    public static final int HEAL_PERCENT = 1;
    public static final int BUFF = 50228;

    private static final Object TIMER = new Object();
    private static final Object CARRY = new Object();

    /**
     * Critical strikes rolled by {@code Native950OffensiveAbilities.hit} since the last drain.
     * The world thread is the only thread that reaches either side, and both entry points drain
     * the counter before they use it, so a strike that throws cannot credit the next character.
     */
    private static int pendingCriticals;

    private Native950EclipsedSoul() { }

    /** True when {@code player} is a native character with Eclipsed Soul on and prayer points left. */
    public static boolean active(Player player) {
        if (player == null || !player.isNative950()) return false;
        Prayer prayer = player.getPrayer();
        return prayer != null && !prayer.isAncientCurses() && prayer.getPrayerpoints() > 0
                && prayer.hasPrayersOn() && prayer.usingPrayer(0, Prayer.ECLIPSED_SOUL);
    }

    /** The critical-strike chance Eclipsed Soul adds to an ability hit, or zero. */
    public static double criticalBonus(Player player) {
        return (active(player) ? CRITICAL_BONUS : 0.0) + Native950InventionCombatPerks.criticalBonus(player); // BIG8 invention: Biting/Equilibrium
    }

    /** Called by the ability damage formula for every hit that rolled a critical strike. */
    public static void noteCritical() { pendingCriticals++; }

    /** Read-only per-hit checkpoint; the caller that owns the whole cast still drains the counter. */
    static int pendingCriticals() { return pendingCriticals; }

    /** Takes and clears the critical strikes rolled since the last call. */
    public static int takeCriticals() { int rolled = pendingCriticals; pendingCriticals = 0; return rolled; }

    /**
     * Arms or refreshes the six-second heal, but only while the prayer is on: "any time they
     * critically strike" is a property of the prayer, and a crit with the prayer off does nothing.
     */
    public static void criticalStrike(Player player) {
        if (!active(player)) return;
        if(remaining(player)==0)player.getTemporaryAttributtes().put(CARRY,0.0);
        player.getTemporaryAttributtes().put(TIMER, Integer.valueOf(HEAL_TICKS));
        refreshBuff(player);
    }

    /** Ticks left on the heal, 0 when it is not running. */
    public static int remaining(Player player) {
        if (player == null) return 0;
        Object value = player.getTemporaryAttributtes().get(TIMER);
        return value instanceof Integer ? Math.max(0, ((Integer) value).intValue()) : 0;
    }

    /** Ends the heal early; only death does this, because switching the prayer off does not. */
    public static void clear(Player player) {
        if (player != null) { player.getTemporaryAttributtes().remove(TIMER);player.getTemporaryAttributtes().remove(CARRY); Native950BuffBar.clear(player,BUFF); }
    }

    /** Prayer toggles hide or restore the timer without changing the independent healing duration. */
    public static void refreshBuff(Player player) {
        if(player==null||!player.isNative950())return;
        Native950LeaguesGlobal.observePrayer(player);
        if(active(player))Native950BuffBar.show(player,BUFF,remaining(player));
        else Native950BuffBar.clear(player,BUFF);
    }

    /**
     * One game tick of the heal. Retains the fractional part of each1%-per-tick payout, so
     * the ten ticks sum to exactly 10% of the pool; pays nothing at or above full life points but
     * still counts the tick down, exactly as the wiki states.
     */
    public static void tick(Player player) {
        int remaining = remaining(player);
        if (remaining <= 0) return;
        if (player.isDead()) { clear(player); return; }
        int max = player.getMaxHitpoints();
        // Duration refreshes cannot reset fractional healing: otherwise a crit every tick at
        //9900LP repeatedly pays90LP, losing90LP over ten pulses. Current maxHP remains dynamic.
        Object carry=player.getTemporaryAttributtes().get(CARRY);
        double total=max*HEAL_PERCENT/100.0+(carry instanceof Number?((Number)carry).doubleValue():0);
        int amount=(int)Math.floor(total+1e-9);
        player.getTemporaryAttributtes().put(CARRY,total-amount);
        if (amount > 0 && player.getHitpoints() < max) Native950DefensiveAbilities.heal(player,amount);
        if (remaining == 1) { player.getTemporaryAttributtes().remove(TIMER);player.getTemporaryAttributtes().remove(CARRY); refreshBuff(player); }
        else player.getTemporaryAttributtes().put(TIMER, Integer.valueOf(remaining - 1));
    }

    /** The hit look a heal payout wears, for a test that wants to find it on the wire. */
    public static Hit.HitLook payoutLook() { return Hit.HitLook.HEALED_DAMAGE; }
}
