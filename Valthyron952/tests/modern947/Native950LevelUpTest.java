package com.rs.game.player.client;

import com.rs.game.player.Skills;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Pure level-up celebration logic: the jingle table, the band boundaries, the milestone rules and
 * the chat lines, plus the two things the live class duplicates and must not drift on - the combat
 * level script and the regional-music jingle handover. No cache is opened; every id comes from
 * resources/native950/level-up-jingles-950.tsv.
 */
public final class Native950LevelUpTest {

    // ------------------------------------------------------------------ the plan

    @Test public void noLevelGainedPlansNothing() {
        assertNull(Native950LevelUp.plan(Skills.COOKING, 30, 30, 50, 50, false));
        assertNull(Native950LevelUp.plan(Skills.COOKING, 30, 29, 50, 50, false));
        assertNull("an unknown stat must not celebrate",
                Native950LevelUp.plan(Skills.SKILL_COUNT, 1, 2, 50, 50, false));
        assertNull(Native950LevelUp.plan(-1, 1, 2, 50, 50, false));
    }

    @Test public void anOrdinaryLevelUsesTheOrdinaryFireworksAndTheRetailChatLine() {
        Native950LevelUp.Celebration plan = Native950LevelUp.plan(Skills.COOKING, 29, 30, 50, 50, false);
        assertEquals(Native950LevelUp.ORDINARY_GRAPHIC, plan.graphic);
        assertFalse(plan.mastery);
        assertEquals("You've just advanced a Cooking level! You have reached level 30.", plan.message);
        assertNull("an ordinary level has no milestone line", plan.milestone);
        assertEquals(16418, plan.jingle);
    }

    @Test public void theArticleFollowsTheSkillNameNotJustTheLetterA() {
        assertTrue(Native950LevelUp.plan(Skills.ATTACK, 29, 30, 50, 50, false).message
                .startsWith("You've just advanced an Attack level!"));
        assertTrue(Native950LevelUp.plan(Skills.INVENTION, 29, 30, 50, 50, false).message
                .startsWith("You've just advanced an Invention level!"));
        assertTrue(Native950LevelUp.plan(Skills.AGILITY, 29, 30, 50, 50, false).message
                .startsWith("You've just advanced an Agility level!"));
        assertTrue(Native950LevelUp.plan(Skills.MINING, 29, 30, 50, 50, false).message
                .startsWith("You've just advanced a Mining level!"));
    }

    @Test public void theJingleBandSwitchesAtFifty() {
        assertEquals(16418, Native950LevelUp.bandJingle(Skills.COOKING, 1));
        assertEquals(16418, Native950LevelUp.bandJingle(Skills.COOKING, 49));
        assertEquals(16139, Native950LevelUp.bandJingle(Skills.COOKING, 50));
        assertEquals(16139, Native950LevelUp.bandJingle(Skills.COOKING, 98));
        assertEquals("a level below the table's first band has no jingle",
                -1, Native950LevelUp.bandJingle(Skills.COOKING, 0));
    }

    @Test public void archaeologyAndNecromancyKeepTheirOwnBands() {
        assertEquals(66728, Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 49));
        assertEquals(66730, Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 50));
        assertEquals(66730, Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 98));
        assertEquals(59334, Native950LevelUp.bandJingle(Skills.ARCHAEOLOGY, 99));
        assertEquals(81844, Native950LevelUp.bandJingle(Skills.NECROMANCY, 1));
        assertEquals("Necromancy has no 50+ jingle; its first band runs to 98",
                81844, Native950LevelUp.bandJingle(Skills.NECROMANCY, 98));
        assertEquals(81840, Native950LevelUp.bandJingle(Skills.NECROMANCY, 99));
    }

    /** The RS3 wiki publishes no cache id for these, so the table must stay empty rather than guess. */
    @Test public void theUnpublishedCombatJinglesStayUnbound() {
        for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE})
            for (int level : new int[] {1, 49, 50, 99, 120})
                assertEquals("skill " + skill + " level " + level + " must have no invented jingle",
                        -1, Native950LevelUp.bandJingle(skill, level));
        assertEquals("Slayer 1-49 is published", 5635, Native950LevelUp.bandJingle(Skills.SLAYER, 49));
        assertEquals("Slayer 50+ is not published, so it stays on the 1-49 row it is documented under",
                5635, Native950LevelUp.bandJingle(Skills.SLAYER, 50));
    }

    // ------------------------------------------------------------------ milestones

    @Test public void levelNinetyNineIsSkillMastery() {
        Native950LevelUp.Celebration plan = Native950LevelUp.plan(Skills.COOKING, 98, 99, 50, 50, false);
        assertTrue(plan.mastery);
        assertEquals(Native950LevelUp.MASTERY_GRAPHIC, plan.graphic);
        assertEquals(Native950LevelUp.event("mastery"), plan.jingle);
        assertEquals("Well done! You've achieved the highest possible level in this skill!", plan.milestone);
    }

    @Test public void levelOneHundredAndTwentyIsTrueSkillMastery() {
        Native950LevelUp.Celebration plan = Native950LevelUp.plan(Skills.HERBLORE, 119, 120, 50, 50, false);
        assertTrue(plan.mastery);
        assertEquals(Native950LevelUp.MASTERY_GRAPHIC, plan.graphic);
        assertEquals(Native950LevelUp.event("mastery"), plan.jingle);
        assertEquals("Well done! You've achieved level 120 Herblore!"
                + " You can now purchase a Master Cape from the respective skill master."
                + " Well done! You've achieved the highest possible level in this skill!", plan.milestone);
    }

    @Test public void aJumpThroughAMilestoneStillCelebratesIt() {
        Native950LevelUp.Celebration plan = Native950LevelUp.plan(Skills.COOKING, 97, 99, 50, 50, false);
        assertTrue(plan.mastery);
        assertEquals(Native950LevelUp.MASTERY_GRAPHIC, plan.graphic);
        assertTrue(plan.message.endsWith("You have reached level 99."));

        Native950LevelUp.Celebration jump = Native950LevelUp.plan(Skills.HERBLORE, 118, 120, 50, 50, false);
        assertTrue(jump.mastery);
        assertTrue(jump.milestone.contains("Master Cape"));
    }

    @Test public void aLevelThatMissesEveryMilestoneHasNoMilestoneLine() {
        assertNull(Native950LevelUp.plan(Skills.HERBLORE, 99, 100, 50, 50, false).milestone);
        assertFalse(Native950LevelUp.plan(Skills.HERBLORE, 99, 100, 50, 50, false).mastery);
        assertEquals(Native950LevelUp.ORDINARY_GRAPHIC,
                Native950LevelUp.plan(Skills.HERBLORE, 99, 100, 50, 50, false).graphic);
    }

    /** A 110-cap stat has no documented mastery fireworks at 110, but does get the cap line. */
    @Test public void aHundredAndTenCapIsACapButNotAMastery() {
        assertEquals(110, Skills.getLevelCap(Skills.MINING));
        Native950LevelUp.Celebration plan = Native950LevelUp.plan(Skills.MINING, 109, 110, 50, 50, false);
        assertFalse(plan.mastery);
        assertEquals(Native950LevelUp.ORDINARY_GRAPHIC, plan.graphic);
        assertEquals("Well done! You've achieved the highest possible level in this skill!", plan.milestone);
        assertEquals(29784, plan.jingle);
    }

    @Test public void theRarerCelebrationWins() {
        // max total level outranks everything
        assertEquals(Native950LevelUp.event("maxlevel"),
                Native950LevelUp.plan(Skills.COOKING, 98, 99, 151, 152, true).jingle);
        // mastery outranks max combat
        assertEquals(Native950LevelUp.event("mastery"),
                Native950LevelUp.plan(Skills.ATTACK, 98, 99, 151, 152, false).jingle);
        // max combat outranks the skill's own band
        assertEquals(Native950LevelUp.event("maxcombat"),
                Native950LevelUp.plan(Skills.HITPOINTS, 97, 98, 151, 152, false).jingle);
        // the skill's own band outranks a plain combat-level gain
        assertEquals(21801, Native950LevelUp.plan(Skills.HITPOINTS, 29, 30, 50, 51, false).jingle);
        // and a skill with no band falls back to the combat jingle only when combat actually moved
        assertEquals(Native950LevelUp.event("combat"),
                Native950LevelUp.plan(Skills.ATTACK, 29, 30, 50, 51, false).jingle);
        assertEquals(-1, Native950LevelUp.plan(Skills.ATTACK, 29, 30, 50, 50, false).jingle);
    }

    @Test public void crossedIsHalfOpenOnTheLowSide() {
        assertTrue(Native950LevelUp.crossed(98, 99, 99));
        assertTrue(Native950LevelUp.crossed(50, 120, 99));
        assertFalse(Native950LevelUp.crossed(99, 100, 99));
        assertFalse(Native950LevelUp.crossed(97, 98, 99));
    }

    // ------------------------------------------------------------------ table integrity

    @Test public void everyTableArchiveIsPinnedAndUsedOnce() {
        List<Integer> archives = Native950LevelUp.archives();
        assertEquals("the table must publish 52 distinct audio archives",
                52, new HashSet<Integer>(archives).size());
        assertEquals(archives.size(), new HashSet<Integer>(archives).size());
        for (Integer archive : archives) assertTrue("nonsense archive " + archive, archive.intValue() > 0);
        Set<Integer> events = new HashSet<Integer>();
        for (String key : new String[] {"mastery", "combat", "maxcombat", "maxlevel"})
            assertTrue("duplicate event jingle " + key, events.add(Integer.valueOf(Native950LevelUp.event(key))));
        assertEquals(22669, Native950LevelUp.event("mastery"));
        assertEquals(8614, Native950LevelUp.event("combat"));
        assertEquals(16696, Native950LevelUp.event("maxcombat"));
        assertEquals(3227, Native950LevelUp.event("maxlevel"));
    }

    @Test public void twentyFourSkillsHaveABoundLevelUpJingle() {
        List<Integer> bound = new ArrayList<Integer>();
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            if (Native950LevelUp.bandJingle(skill, 1) >= 0) bound.add(Integer.valueOf(skill));
        assertEquals("the RS3 wiki publishes a cache id for 24 of the 29 stats: " + bound, 24, bound.size());
        for (int skill : new int[] {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.MAGIC, Skills.RANGE})
            assertFalse(bound.contains(Integer.valueOf(skill)));
    }

    // ------------------------------------------------------------------ the two duplications

    /**
     * {@code Native950LevelUp.combatLevel} restates cache script 1432 so the celebration can ask
     * what the combat level was before this level-up. It must agree with the engine's own reading
     * on every stat set, which is the point of testing it against a real {@link Skills}.
     */
    @Test public void theCombatLevelMirrorAgreesWithSkills() {
        Skills skills = new Skills();
        Random random = new Random(950);
        int[] inputs = {Skills.ATTACK, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY,
                Skills.DEFENCE, Skills.HITPOINTS, Skills.PRAYER, Skills.SUMMONING};
        for (int trial = 0; trial < 400; trial++) {
            for (int skill : inputs) {
                int level = 1 + random.nextInt(Skills.getLevelCap(skill));
                skills.setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            }
            assertEquals("stat set " + trial, skills.getCombatLevelWithSummoning(),
                    Native950LevelUp.combatLevel(skills, -1, 0));
        }
    }

    @Test public void theCombatLevelMirrorHonoursTheOverride() {
        Skills skills = new Skills();
        skills.setXpWithoutRefresh(Skills.ATTACK, Skills.getXPForLevel(Skills.ATTACK, 60));
        int with60 = Native950LevelUp.combatLevel(skills, -1, 0);
        int with1 = Native950LevelUp.combatLevel(skills, Skills.ATTACK, 1);
        assertTrue("forcing Attack down must not raise the combat level", with1 <= with60);
        assertEquals(with60, Native950LevelUp.combatLevel(skills, Skills.ATTACK, 60));
    }

    /**
     * The one verified 950 audio frame replaces the streamed track, so a jingle has to hand the
     * region's own resource back when the client reports the jingle finished (client opcode 110).
     */
    @Test public void aJingleRestoresTheRegionalTrack() {
        final List<Integer> played = new ArrayList<Integer>();
        Native950RegionMusic music = new Native950RegionMusic(
                region -> region.intValue() == 12850
                        ? new Native950RegionMusicCatalog.Track("Harmony", 58, 36067) : null,
                archive -> played.add(Integer.valueOf(archive)));
        music.start(12850);
        assertEquals(1, played.size());
        assertEquals(36067, played.get(0).intValue());

        music.playJingle(16418);
        assertEquals(16418, played.get(1).intValue());
        assertEquals(16418, music.jingleArchiveId());
        assertEquals("the region's own selection is untouched while a jingle plays",
                36067, music.archiveId());

        // A completion report for anything else must not disturb the jingle.
        music.requestReplay(999);
        assertEquals(2, played.size());

        music.requestReplay(16418);
        assertEquals(3, played.size());
        assertEquals("the jingle's completion restores the region's track", 36067, played.get(2).intValue());
        assertEquals(-1, music.jingleArchiveId());
    }

    @Test public void walkingOutOfTheRegionWhileAJingleIsPlayingSelectsTheNewTrack() {
        final List<Integer> played = new ArrayList<Integer>();
        Native950RegionMusic music = new Native950RegionMusic(
                region -> region.intValue() == 12850
                        ? new Native950RegionMusicCatalog.Track("Harmony", 58, 36067) : null,
                archive -> played.add(Integer.valueOf(archive)));
        music.start(12850);
        music.playJingle(16418);
        music.update(12851);
        assertEquals("an unmapped region stops the music", -1, played.get(2).intValue());
        assertEquals(-1, music.jingleArchiveId());
        music.requestReplay(16418);
        assertEquals("a stale jingle completion after the region changed plays nothing",
                3, played.size());
    }

    @Test public void aClosedControllerIgnoresJingles() {
        final List<Integer> played = new ArrayList<Integer>();
        Native950RegionMusic music = new Native950RegionMusic(region -> null,
                archive -> played.add(Integer.valueOf(archive)));
        music.start(12850);
        music.close();
        music.playJingle(16418);
        music.requestReplay(16418);
        assertEquals("nothing may be written after logout", 1, played.size());
    }

    @Test public void discordAnnouncesNinetyNineAndTheSkillCap() {
        assertEquals("Harry has reached level 99 Cooking.",
                Native950Discord.levelLines("Harry", "Cooking", 99, 98, 99, false).get(0));
        List<String> slayer = Native950Discord.levelLines("Harry", "Slayer", 120, 98, 120, false);
        assertEquals("Harry has reached level 99 Slayer.", slayer.get(0));
        assertEquals("Harry has reached level 120 Slayer.", slayer.get(1));
        assertTrue(Native950Discord.levelLines("Harry", "Cooking", 99, 20, 21, false).isEmpty());
        assertEquals("everyone", Native950Discord.plain("@everyone"));
        assertEquals("A player", Native950Discord.plain("@"));
    }
}
