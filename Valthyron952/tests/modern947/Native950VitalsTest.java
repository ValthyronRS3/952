package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Prayer;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Round 6 stream vitals: the arithmetic and the owners behind live defects D1 and D2, the native
 * Wilderness bounds and the kept-on-death table. No cache: the full routes are proven by
 * {@code Native950VitalsAcceptance}.
 */
public class Native950VitalsTest {
    private String previous;
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
        channel = new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() { return new InetSocketAddress("127.0.0.1", 43650); }
        };
        player = Player.createNative950("vitals-test", new WorldTile(3222, 3218, 0), channel);
        player.setActive(true);
        constitution(10);
    }

    @After public void close() {
        channel.finishAndReleaseAll();
        if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
        else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
    }

    // ------------------------------------------------------------------ wiki arithmetic

    /** Wiki "Life points": 0.1% of maximum every 6 s, "rounded down on multiples of 1,000". */
    @Test public void naturalRegenerationUsesTheWikiThousandsRule() {
        assertEquals(1, Native950Vitals.naturalLifePoints(1000, false));
        assertEquals(1, Native950Vitals.naturalLifePoints(1990, false));
        assertEquals(9, Native950Vitals.naturalLifePoints(9900, false));   // "uses 9 as base value"
        assertEquals(10, Native950Vitals.naturalLifePoints(10100, false)); // "uses 10 as base value"
        assertEquals(0, Native950Vitals.naturalLifePoints(999, false));
        assertEquals(0, Native950Vitals.naturalLifePoints(0, false));
        assertEquals(18, Native950Vitals.naturalLifePoints(9900, true));   // Fortitude "Doubles base regeneration"
    }

    /** Wiki "Constitution": resting "restores 1% of life points (rounded up) every 6 seconds". */
    @Test public void restingIsOnePercentRoundedUp() {
        assertEquals(10, Native950Vitals.restingLifePoints(1000));
        assertEquals(11, Native950Vitals.restingLifePoints(1050));
        assertEquals(99, Native950Vitals.restingLifePoints(9900));
    }

    /** Rapid Heal 3 s, Rapid Renewal 1.2 s, both only out of combat; the base cycle is 10 ticks. */
    @Test public void rapidPrayersShortenTheCycleOnlyOutOfCombat() {
        assertEquals(10, Native950Vitals.naturalInterval(false, false, false));
        assertEquals(5, Native950Vitals.naturalInterval(false, true, false));
        assertEquals(2, Native950Vitals.naturalInterval(false, false, true));
        assertEquals(2, Native950Vitals.naturalInterval(false, true, true));
        assertEquals(10, Native950Vitals.naturalInterval(true, true, true));
    }

    // ------------------------------------------------------------------ D1: the owner

    /**
     * THE LIVE DEFECT (D1) and the unit: a 1,000-LP character (engine max 100) heals 1 LP per 10 ticks,
     * carried as a fraction - so one engine unit after 100 ticks, never 0 and never 10 per cycle.
     */
    @Test public void aThousandLifePointCharacterHealsOneLifePointPerCycleCarriedAsAFraction() {
        assertEquals(100, player.getMaxHitpoints());
        player.setHitpoints(10);
        tick(99);
        assertEquals("nine cycles are nine carried life points, not yet a whole unit", 10, player.getHitpoints());
        assertEquals(9, Native950Vitals.carriedLifePoints(player));
        tick(1);
        assertEquals(11, player.getHitpoints());
        assertEquals(0, Native950Vitals.carriedLifePoints(player));
        tick(100);
        assertEquals(12, player.getHitpoints());
    }

    /** 9,900 LP heals 9 LP a cycle: two cycles are 18 LP = one unit and 8 carried. */
    @Test public void aNineThousandNineHundredLifePointCharacterHealsNinePerCycle() {
        constitution(99);
        assertEquals(990, player.getMaxHitpoints());
        player.setHitpoints(500);
        tick(10);
        assertEquals(500, player.getHitpoints());
        assertEquals(9, Native950Vitals.carriedLifePoints(player));
        tick(10);
        assertEquals(501, player.getHitpoints());
        assertEquals(8, Native950Vitals.carriedLifePoints(player));
    }

    @Test public void fullLifePointsClearTheCarryAndNeverOverheal() {
        player.setHitpoints(99);
        tick(95);
        assertEquals(99, player.getHitpoints());
        tick(5);
        assertEquals(100, player.getHitpoints());
        assertEquals(0, Native950Vitals.carriedLifePoints(player));
        tick(300);
        assertEquals(100, player.getHitpoints());
        player.setHitpoints(120); // an overheal is left alone, as it always was for native characters
        tick(50);
        assertEquals(120, player.getHitpoints());
    }

    @Test public void theDeadDoNotRegenerate() {
        player.setHitpoints(0);
        tick(200);
        assertEquals(0, player.getHitpoints());
    }

    /** Accept Aid keeps its Lunar meaning: toggling it neither starts nor changes native regeneration. */
    @Test public void acceptAidIsStillALunarToggleAndDoesNotGateRegeneration() {
        assertFalse(player.isAcceptingAid());
        player.setHitpoints(10);
        tick(100);
        assertEquals(11, player.getHitpoints());
        player.switchAcceptAid();
        assertTrue(player.isAcceptingAid());
        tick(100);
        assertEquals("the same rate with Accept Aid on", 12, player.getHitpoints());
    }

    @Test public void rapidRenewalRestoresEveryTwoTicks() throws Exception {
        activate(0, Native950Vitals.RAPID_RENEWAL);
        player.setHitpoints(10);
        tick(20); // ten 1-LP heals
        assertEquals(11, player.getHitpoints());
    }

    @Test public void rapidHealRestoresEveryFiveTicks() throws Exception {
        activate(0, Native950Vitals.RAPID_HEAL);
        player.setHitpoints(10);
        tick(50);
        assertEquals(11, player.getHitpoints());
    }

    @Test public void fortitudeDoublesTheBaseRate() throws Exception {
        activate(1, Native950Vitals.FORTITUDE);
        player.setHitpoints(10);
        tick(50); // five cycles of 2 LP
        assertEquals(11, player.getHitpoints());
    }

    /** Resting adds 1% on its own clock, on top of the natural 0.1%. */
    @Test public void restingAddsOnePercentOnItsOwnClock() {
        player.setHitpoints(10);
        player.setResting(true);
        tick(10); // 1 LP natural + 10 LP resting = 11 LP
        assertEquals(11, player.getHitpoints());
        assertEquals(1, Native950Vitals.carriedLifePoints(player));
    }

    // ------------------------------------------------------------------ D2: the respawn

    /**
     * THE LIVE DEFECT (D2): a respawn read the maximum from a drained Constitution level. Stats are now
     * restored to their experience level first, then life points are filled to the maximum that gives.
     */
    @Test public void respawnRestoresDrainedStatsBeforeFillingLifePoints() {
        player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 1);
        player.getSkills().setLevelWithoutRefresh(Skills.ATTACK, 1);
        player.getSkills().setXpWithoutRefresh(Skills.ATTACK, Skills.getXPForLevel(Skills.ATTACK, 30));
        assertEquals(10, player.getMaxHitpoints());
        player.setHitpoints(0);
        Native950Vitals.respawn(player, "test");
        assertEquals(10, player.getSkills().getLevel(Skills.HITPOINTS));
        assertEquals(30, player.getSkills().getLevel(Skills.ATTACK));
        assertEquals(100, player.getMaxHitpoints());
        assertEquals("1,000 life points, not 100", 100, player.getHitpoints());
    }

    // ------------------------------------------------------------------ ;;nxt

    @Test public void everyDevelopmentSubCommandIsLoggedBeforeDispatch() {
        String out = captured(() -> Native950DevelopmentCommands.handle(player, channel, ";;nxt level 21 15"));
        assertTrue(out, out.contains("Development command dispatch: nxt level 21 15"));
        out = captured(() -> Native950DevelopmentCommands.handle(player, channel, ";;nxt status"));
        assertTrue(out, out.contains("Development command dispatch: nxt status"));
    }

    /** RS3 Constitution starts at level 10; the developer command no longer builds a 100-LP character. */
    @Test public void constitutionCannotBeSetBelowTen() {
        Native950DevelopmentCommands.handle(player, channel, ";;nxt level 3 1");
        assertEquals(10, player.getSkills().getLevel(Skills.HITPOINTS));
        Native950DevelopmentCommands.handle(player, channel, ";;nxt level 3 12");
        assertEquals(12, player.getSkills().getLevel(Skills.HITPOINTS));
    }

    // ------------------------------------------------------------------ Wilderness bounds

    /** The legacy strip east of Varrock is not the Wilderness; the wall row is the southern edge. */
    @Test public void nativeWildernessBoundsDropTheVarrockStrip() {
        WorldTile varrockEast = new WorldTile(3270, 3428, 0), south = new WorldTile(3265, 3300, 0);
        assertTrue("the legacy box still claims it", com.rs.game.player.controllers.Wilderness.isAtWild(varrockEast));
        assertFalse(Native950Wilderness.contains(varrockEast));
        assertFalse(Native950Wilderness.contains(south));
        assertFalse("the wall itself", Native950Wilderness.contains(new WorldTile(3100, 3522, 0)));
        assertTrue("the first row north of the wall", Native950Wilderness.contains(new WorldTile(3100, 3523, 0)));
        assertTrue(Native950Wilderness.inSafeStrip(new WorldTile(3100, 3524, 0)));
        assertFalse(Native950Wilderness.inSafeStrip(new WorldTile(3100, 3525, 0)));
        assertTrue("the Wilderness Agility Course entrance", Native950Wilderness.contains(new WorldTile(2998, 3916, 0)));
        assertFalse("legacy underground box A is a crate room on this map", Native950Wilderness.contains(new WorldTile(3060, 10110, 0)));
        assertFalse("Edgeville", Native950Wilderness.contains(new WorldTile(3094, 3491, 0)));
    }

    // ------------------------------------------------------------------ kept on death

    @Test public void theKeptOnDeathTableIsPinnedAndLoaded() {
        assertTrue(Native950KeptOnDeath.size() > 29000);
        Native950KeptOnDeath.resetLiveChecks();
        assertEquals(Native950KeptOnDeath.Rule.ALWAYS, Native950KeptOnDeath.rule(1265, id -> "Bronze pickaxe"));
        assertEquals(Native950KeptOnDeath.Rule.ALWAYS, Native950KeptOnDeath.rule(590, id -> "Tinderbox"));
        assertEquals(Native950KeptOnDeath.Rule.ALWAYS, Native950KeptOnDeath.rule(1307, id -> "Bronze 2h sword"));
        assertNull("legacy rune ids are not in the wiki table", Native950KeptOnDeath.rule(1127, id -> "Rune platebody"));
        Native950KeptOnDeath.resetLiveChecks();
        assertNull("a cache that renamed the id loses the rule", Native950KeptOnDeath.rule(1265, id -> "Something else"));
        Native950KeptOnDeath.resetLiveChecks();
    }

    /** Items Kept on Death: always = kept outside the Wilderness; alwaysinclwild and safe = kept everywhere. */
    @Test public void keptFreeFollowsTheWikiBehaviours() {
        assertTrue(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.ALWAYS, false));
        assertFalse(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.ALWAYS, true));
        assertTrue(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.ALWAYS_INCL_WILD, true));
        assertTrue(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.SAFE, true));
        assertFalse(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.RECLAIMABLE, false));
        assertFalse("never is not destroyed by this stream", Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.NEVER, false));
        assertFalse(Native950KeptOnDeath.keptFree(Native950KeptOnDeath.Rule.DROPPED, false));
        assertFalse(Native950KeptOnDeath.keptFree(null, false));
    }

    // ------------------------------------------------------------------ helpers

    private void tick(int ticks) { for (int i = 0; i < ticks; i++) Native950Vitals.tick(player); }

    private void constitution(int level) {
        player.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, Skills.getXPForLevel(Skills.HITPOINTS, level));
        player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, level);
    }

    private void activate(int book, int index) throws Exception {
        Prayer prayer = player.getPrayer();
        boolean[][] flags = {new boolean[Prayer.NORMAL_PRAYERS_SIZE], new boolean[Prayer.CURSE_PRAYERS_SIZE]};
        flags[book][index] = true;
        field("onPrayers").set(prayer, flags);
        field("onPrayersCount").setInt(prayer, 1);
        field("ancientcurses").setBoolean(prayer, book == 1);
    }

    private static Field field(String name) throws Exception {
        Field field = Prayer.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static String captured(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bytes, true));
        try { action.run(); } finally { System.setOut(original); }
        return bytes.toString();
    }
}
