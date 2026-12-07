package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import static org.junit.Assert.*;

/** SKILLS15 crafting: the pure formulas (harp success chart, true skill mastery, milestone tiers, sequence tables). */
public class Native950CraftingSkills15Test {
    private Player player; private EmbeddedChannel channel;
    @Before public void setup() { channel = new EmbeddedChannel(); player = Player.createNative950("craft15-test", new WorldTile(3217, 3258, 0), channel); }
    @After public void close() { channel.finishAndReleaseAll(); }

    /** Module:Skilling success chart stat_random: floor(low*(99-L)/98) + floor(high*(L-1)/98), Lua floor on negatives. */
    @Test public void harpInterpolationFollowsTheWikiModule() {
        assertEquals(19 + 135, Native950CraftingHarp.interpolate(80, 180, 75));
        assertEquals(180, Native950CraftingHarp.interpolate(80, 180, 99));
        assertEquals(-9 + 200, Native950CraftingHarp.interpolate(80, 180, 110)); // floor(-880/98) = -9, as Lua math.floor
        assertEquals(Math.floorDiv(-10 * 24, 98) + Math.floorDiv(90 * 74, 98), Native950CraftingHarp.interpolate(-10, 90, 75));
    }
    @Test public void harpNotesUseTheChartRowOfTheTuningState() {
        int level = 99, inTune = 10000 * Native950CraftingHarp.interpolate(80, 180, level), tenOff = 10000 * Native950CraftingHarp.interpolate(70, 170, level);
        assertTrue(Native950CraftingHarp.note(level, 0, inTune - 1));
        assertFalse(Native950CraftingHarp.note(level, 0, inTune));
        assertTrue(Native950CraftingHarp.note(level, 1, tenOff - 1));
        assertFalse(Native950CraftingHarp.note(level, 1, tenOff));
        assertTrue("a 100% detuned harp row (-10/90) still has a chance at 99", Native950CraftingHarp.note(99, 9, 0));
    }
    @Test public void trueSkillMasteryNeedsVirtual120EverywhereOnEachSkillsOwnCurve() {
        for (int s = 0; s < Skills.SKILL_COUNT; s++) player.getSkills().setXpWithoutRefresh(s, Skills.getXPForLevel(s, 120));
        assertTrue(Native950CraftingSkills15.trueSkillMastery(player));
        player.getSkills().setXpWithoutRefresh(Skills.INVENTION, Skills.getXPForLevel(Skills.INVENTION, 120) - 1);
        assertFalse(Native950CraftingSkills15.trueSkillMastery(player));
        player.getSkills().setXpWithoutRefresh(Skills.INVENTION, Skills.getXPForLevel(Skills.INVENTION, 120));
        player.getSkills().setXpWithoutRefresh(Skills.CRAFTING, Skills.getXPForLevel(Skills.CRAFTING, 99));
        assertFalse(Native950CraftingSkills15.trueSkillMastery(player));
    }
    @Test public void milestoneUnlocksTenToEighteenAreCapesTenToNinety() {
        assertNull(Native950CraftingSkills15.milestoneGate(9));
        assertNull(Native950CraftingSkills15.milestoneGate(19));
        for (int unlock = 10; unlock <= 18; unlock++) assertNotNull(Native950CraftingSkills15.milestoneGate(unlock));
    }
    @Test public void everyGemRowHasOneRegularAndAtMostOneCrystalSequence() {
        java.util.Set<Integer> gems = new java.util.HashSet<>(), seqs = new java.util.HashSet<>();
        for (int[] g : Native950CraftingSkills15.GEM_CUT) { assertTrue(gems.add(g[0])); assertTrue(seqs.add(g[1])); if (g[2] >= 0) assertTrue(seqs.add(g[2])); }
        assertEquals(12, gems.size());
    }
    @Test public void urnTablesNameEachUrnOnce() {
        java.util.Set<Integer> add = new java.util.HashSet<>(), teleport = new java.util.HashSet<>();
        for (int[] u : Native950CraftingSkills15.URN_ADD) assertTrue(add.add(u[0]));
        for (int[] u : Native950CraftingSkills15.URN_TELEPORT) assertTrue(teleport.add(u[0]));
        assertEquals(57, add.size()); // = the 57 "Urn rune:" rows
        assertEquals(45, teleport.size());
        assertEquals(10829, Native950CraftingSkills15.urnTeleportSequence(20384));
        assertEquals(-1, Native950CraftingSkills15.urnTeleportSequence(20354)); // cooking urns: the Cooking pass owns their teleport
    }
}
