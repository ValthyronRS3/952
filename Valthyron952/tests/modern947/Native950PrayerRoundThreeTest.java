package modern947;

import com.rs.game.player.client.Native950EclipsedSoul;
import com.rs.game.player.client.Native950Fortitude;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The arithmetic of the two prayers round 3 gave an effect to, without a world or a cache.
 *
 * <p>Both classes keep their published numbers in a pure form on purpose, so the exact wiki values
 * can be pinned here and the acceptance programs can spend their ticks on the routing instead.
 */
public final class Native950PrayerRoundThreeTest {

    // ---------------------------------------------------------------- Eclipsed Soul

    /** "+4% critical strike chance" - the number the ability formula adds to its 0.10 base. */
    @Test public void eclipsedSoulAddsFourPercentCriticalChance() {
        assertEquals(0.04, Native950EclipsedSoul.CRITICAL_BONUS, 1e-9);
        // The whole point of the value: a 0.12 roll is uncritical at 0.10 and critical at 0.14.
        assertTrue(0.12 >= 0.10);
        assertTrue(0.12 < 0.10 + Native950EclipsedSoul.CRITICAL_BONUS);
    }

    /**
     * "heals the player for 1% of their max life points every 0.6 seconds for six seconds
     * (resulting in 10% life points healed over time)". 0.6 s is one tick, so ten payouts must sum
     * to exactly a tenth of the pool at every pool size - which a per-tick floor would not do.
     */
    @Test public void tenEclipsedSoulPayoutsAreExactlyATenthOfThePool() {
        for (int max : new int[] {10, 99, 100, 101, 330, 500, 990, 1200, 1387}) {
            int paid = 0;
            for (int elapsed = 0; elapsed < Native950EclipsedSoul.HEAL_TICKS; elapsed++)
                paid += max * Native950EclipsedSoul.HEAL_PERCENT * (elapsed + 1) / 100
                        - max * Native950EclipsedSoul.HEAL_PERCENT * elapsed / 100;
            assertEquals("pool " + max, max / 10, paid);
        }
    }

    @Test public void eclipsedSoulRunsForSixSeconds() {
        // Ten 600 ms ticks.
        assertEquals(10, Native950EclipsedSoul.HEAL_TICKS);
    }

    // ---------------------------------------------------------------- Fortitude

    /** "+15% Defence", applied to the already prayer-boosted level. */
    @Test public void fortitudeRaisesDefenceByFifteenPercent() {
        assertEquals(15, Native950Fortitude.DEFENCE_PERCENT);
        assertEquals(113, Native950Fortitude.boostedDefence(99));
        assertEquals(1, Native950Fortitude.boostedDefence(1));
        assertEquals(115, Native950Fortitude.boostedDefence(100));
        // Never below the level it was given, and a non-positive level is passed through.
        for (int level = -5; level <= 120; level++)
            assertTrue("level " + level, Native950Fortitude.boostedDefence(level) >= level);
        assertEquals(0, Native950Fortitude.boostedDefence(0));
    }

    /**
     * "+3% damage reduction". Engine hitpoints are tenths of a life point, so the reduction rounds
     * to nearest: flooring would make the prayer do nothing at all below 330 life points, which is
     * most of what a creature in this tree hits for.
     */
    @Test public void fortitudeTakesThreePercentOffAnIncomingBlow() {
        assertEquals(3, Native950Fortitude.DAMAGE_REDUCTION_PERCENT);
        assertEquals(97, Native950Fortitude.reduced(100));
        assertEquals(44, Native950Fortitude.reduced(45));   // 1.35 rounds to 1
        assertEquals(16, Native950Fortitude.reduced(16));   // 0.48 rounds to 0
        assertEquals(16, Native950Fortitude.reduced(17));   // 0.51 rounds to 1
        assertEquals(0, Native950Fortitude.reduced(0));
        assertEquals(0, Native950Fortitude.reduced(-4));
        // Never negative, never larger than the blow, never more than 3% plus the rounding step.
        for (int damage = 0; damage <= 3000; damage++) {
            int after = Native950Fortitude.reduced(damage);
            assertTrue("damage " + damage, after >= 0 && after <= damage);
            assertTrue("damage " + damage, damage - after <= damage * 3 / 100 + 1);
        }
    }
}
