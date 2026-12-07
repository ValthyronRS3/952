package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Lap ordering and reward arithmetic for every table-driven Agility course. The XP figures are the
 * RS3 wiki values: Barbarian Outpost Agility Course/Basic (40/30/15/40/22.5/22.5 + 180 lap, 10 for the
 * entry pipe), Wilderness Agility Course/Obstacles (12.5/20/20/20 + 498.9 lap = 571.4, 15 for the
 * gate), Burthorpe Agility Course/Obstacles (7 x 9.2 + 74.8 = 139.2), Gnome Stronghold Agility Course
 * "Advanced course" (4 x 220 + 893) and Barbarian Outpost Agility Course/Advanced (150 x5, 152, 1,028).
 */
public final class Native950AgilityCoursesTest {
    private final EmbeddedChannel channel=new EmbeddedChannel();
    private final Player player=Player.createNative950("agilitytest",new WorldTile(2532,3546,0),channel);
    @After public void cleanup(){channel.finishAndReleaseAll();}

    @Test public void barbarianBonusRequiresBothOrderedWallsAndIsAwardedOnce() {
        int course=Native950AgilityCourses.BARBARIAN,laps=player.getLapsRan();
        double xp=0;for(int stage=0;stage<4;stage++)xp+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(125,xp,1e-9);assertEquals(3,Native950AgilityCourses.stage(player,course));
        assertEquals(0,Native950AgilityCourses.complete(player,course,-2),1e-9);
        assertEquals(3,Native950AgilityCourses.stage(player,course));
        assertEquals(22.5,Native950AgilityCourses.complete(player,course,4),1e-9);
        assertEquals(laps,player.getLapsRan());
        assertEquals(202.5,Native950AgilityCourses.complete(player,course,5),1e-9);
        assertEquals(laps+1,player.getLapsRan());assertEquals(-1,Native950AgilityCourses.stage(player,course));
        assertEquals(1,Native950AgilityProgress.laps(player,course));
        assertEquals(22.5,Native950AgilityCourses.complete(player,course,5),1e-9);
        assertEquals(laps+1,player.getLapsRan());
    }

    @Test public void skippedOrRepeatedBarbarianObstacleCannotCarryLapCredit() {
        int course=Native950AgilityCourses.BARBARIAN,laps=player.getLapsRan();
        Native950AgilityCourses.complete(player,course,0);Native950AgilityCourses.complete(player,course,2);
        assertEquals(-1,Native950AgilityCourses.stage(player,course));
        for(int stage=3;stage<=5;stage++)Native950AgilityCourses.complete(player,course,stage);
        assertEquals(laps,player.getLapsRan());
        for(int stage=0;stage<=4;stage++)Native950AgilityCourses.complete(player,course,stage);
        Native950AgilityCourses.complete(player,course,4);Native950AgilityCourses.complete(player,course,5);
        assertEquals(laps,player.getLapsRan());
        assertEquals(0,Native950AgilityProgress.laps(player,course));
    }

    @Test public void wildernessLapMatchesTheWikiFiveHundredSeventyOnePointFour() {
        int course=Native950AgilityCourses.WILDERNESS,laps=player.getLapsRan();
        double xp=0;for(int stage=0;stage<5;stage++)xp+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(571.4,xp,1e-9);assertEquals(laps+1,player.getLapsRan());
        assertEquals(0,Native950AgilityCourses.complete(player,course,4),1e-9);
        assertEquals(laps+1,player.getLapsRan());
        assertEquals(15,Native950AgilityCourses.complete(player,course,-1),1e-9);
    }

    @Test public void wildernessSwordRaisesOnlyTheLapBonus() {
        assertEquals(498.9,Native950AgilityCourses.wildernessLapBonus(false),1e-9);
        assertEquals(523.8,Native950AgilityCourses.wildernessLapBonus(true),1e-9);
        // The four obstacles are unaffected, so a sworded lap is 571.4 - 498.9 + 523.8 = 596.3.
        assertEquals(596.3,571.4-Native950AgilityCourses.wildernessLapBonus(false)+Native950AgilityCourses.wildernessLapBonus(true),1e-9);
    }

    @Test public void reversePassageOrInterruptedCourseRetiresOnlyThatCourseProgress() {
        Native950AgilityCourses.stage(player,Native950AgilityCourses.BARBARIAN,4);
        Native950AgilityCourses.stage(player,Native950AgilityCourses.WILDERNESS,3);
        assertEquals(15,Native950AgilityCourses.complete(player,Native950AgilityCourses.WILDERNESS,-1),1e-9);
        assertEquals(-1,Native950AgilityCourses.stage(player,Native950AgilityCourses.WILDERNESS));
        assertEquals(4,Native950AgilityCourses.stage(player,Native950AgilityCourses.BARBARIAN));
        Native950AgilityCourses.clear(player,Native950AgilityCourses.BARBARIAN);
        assertEquals(22.5,Native950AgilityCourses.complete(player,Native950AgilityCourses.BARBARIAN,5),1e-9);
        assertEquals(0,player.getLapsRan());
    }

    @Test public void burthorpeLapIsOneHundredThirtyNinePointTwo() {
        int course=Native950AgilityCourses.BURTHORPE;
        double xp=0;for(int stage=0;stage<=6;stage++)xp+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(139.2,xp,1e-9);
        assertEquals(1,Native950AgilityProgress.laps(player,course));
        assertEquals(0,Native950AgilityCourses.complete(player,course,-2),1e-9);
    }

    @Test public void advancedCourseLapsMatchTheWikiTotals() {
        double gnome=0;
        for(int stage=0;stage<=3;stage++)gnome+=Native950AgilityCourses.complete(player,Native950AgilityCourses.GNOME_ADVANCED,stage);
        assertEquals(1773,gnome,1e-9); // + the three shared basic obstacles (10+10+7.5 = 27.5) = 1,800.5 per lap
        double barbarian=0;
        for(int stage=0;stage<=5;stage++)barbarian+=Native950AgilityCourses.complete(player,Native950AgilityCourses.BARBARIAN_ADVANCED,stage);
        assertEquals(1930,barbarian,1e-9); // + the shared ropeswing (40) and log balance (30) = 2,000 per lap
    }

    @Test public void advancedGnomeSignpostFailKeepsExperienceButLosesTheLap() {
        int course=Native950AgilityCourses.GNOME_ADVANCED;
        Native950AgilityCourses.complete(player,course,0);
        assertEquals(0,Native950AgilityCourses.stage(player,course));
        Native950AgilityCourses.Obstacle signpost=Native950AgilityCourses.row(course,1);
        assertEquals(Native950AgilityFailure.PASS_NOLAP,signpost.fail);
        assertEquals(220,Native950AgilityCourses.complete(player,signpost,true),1e-9);
        assertEquals(-1,Native950AgilityCourses.stage(player,course));
        double rest=0;for(int stage=2;stage<=3;stage++)rest+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(440,rest,1e-9); // no 893 lap bonus after a failed signpost
        assertEquals(0,Native950AgilityProgress.laps(player,course));
    }

    @Test public void hefinScalesObstacleAndLapExperienceByLevelBand() {
        int course=Native950AgilityCourses.HEFIN;
        player.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,77));
        player.getSkills().set(Skills.AGILITY,77);
        // Merge round 2: the sixth obstacle ("Merge with light creature", NPC 20274/20276) is
        // implemented, so the lap is six obstacles and the lap bonus - the retail 1,200 at level 77.
        double lap=0;for(int stage=0;stage<=5;stage++)lap+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(6*80+720,lap,1e-9);
        player.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,97));
        player.getSkills().set(Skills.AGILITY,97);
        lap=0;for(int stage=0;stage<=5;stage++)lap+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(6*133.33+1200,lap,1e-9);
    }

    @Test public void hetsOasisLapIsTwoThousandAndFortyFive() {
        int course=Native950AgilityCourses.HETS;
        double xp=0;for(int stage=0;stage<=15;stage++)xp+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(2045,xp,1e-9);
        assertEquals(1,Native950AgilityProgress.laps(player,course));
        assertEquals(0,Native950AgilityCourses.hetsFails(player));
    }

    @Test public void hetsOasisLapBonusLosesOnePercentPerFailedObstacle() {
        assertEquals(1030,Native950AgilityCourses.hetsLapBonus(0),1e-9);
        assertEquals(1019.7,Native950AgilityCourses.hetsLapBonus(1),1e-9);
        assertEquals(927,Native950AgilityCourses.hetsLapBonus(10),1e-9);
        // A failed obstacle is still traversed: 1 experience, one stack and no lost lap progress.
        int course=Native950AgilityCourses.HETS;
        Native950AgilityCourses.Obstacle palm=Native950AgilityCourses.row(course,0);
        assertEquals(Native950AgilityFailure.PASS_ONE_XP,palm.fail);
        assertEquals(1,Native950AgilityCourses.complete(player,palm,true),1e-9);
        assertEquals(1,Native950AgilityCourses.hetsFails(player));
        assertEquals(0,Native950AgilityCourses.stage(player,course));
        double rest=0;for(int stage=1;stage<=15;stage++)rest+=Native950AgilityCourses.complete(player,course,stage);
        assertEquals(2045-75+1-10.3,rest+1,1e-9);
        assertEquals(0,Native950AgilityCourses.hetsFails(player));
    }

    /** Shortcuts ("Shortcuts", "List of current shortcuts"): level and experience per crossing. */
    @Test public void agilityShortcutsCarryTheirWikiLevelAndExperience() {
        java.util.Map<Integer,double[]> expected=new java.util.HashMap<>();
        expected.put(11844,new double[]{5,0.5});   expected.put(2322,new double[]{10,3});
        expected.put(2323,new double[]{10,3});     expected.put(9300,new double[]{13,0});
        expected.put(9301,new double[]{16,0});     expected.put(9302,new double[]{16,0});
        expected.put(2296,new double[]{20,8.5});   expected.put(9309,new double[]{26,0});
        expected.put(9310,new double[]{26,0});     expected.put(2333,new double[]{30,0});
        expected.put(2335,new double[]{30,0});     expected.put(35997,new double[]{33,4});
        expected.put(35998,new double[]{33,4});    expected.put(35999,new double[]{33,4});
        expected.put(77424,new double[]{34,10});   expected.put(91250,new double[]{19,0});
        expected.put(91251,new double[]{19,0});    expected.put(76210,new double[]{38,0});
        expected.put(9323,new double[]{48,0});     expected.put(44339,new double[]{61,0});
        expected.put(9293,new double[]{70,10});    expected.put(82605,new double[]{71,0});
        expected.put(9294,new double[]{80,12.5});
        java.util.Set<String> skills11=new java.util.HashSet<>();
        for (String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11-950.tsv")) skills11.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]);
        for (String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11p2-950.tsv")) skills11.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]); // SKILLS11P2 agility: Native950AgilitySkills11P2Test
        for (String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills15-950.tsv")) skills11.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]); // SKILLS15 agility: Native950AgilitySkills15Test
        java.util.Set<Integer> seen=new java.util.HashSet<>();
        for (Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES) {
            if (row.course!=Native950AgilityCourses.SHORTCUT) continue;
            if (skills11.contains(row.id+"@"+row.x+","+row.y+","+row.plane)) continue; // SKILLS11 agility: Native950AgilitySkills11TablesTest
            double[] wiki=expected.get(row.id);
            assertNotNull("unexpected shortcut "+row.id,wiki);
            assertEquals("level for "+row.id,(int) wiki[0],row.level);
            assertEquals("experience for "+row.id,wiki[1],row.xp,1e-9);
            assertEquals("a shortcut must not join a lap: "+row.id,-1,row.stage);
            assertEquals("a shortcut cannot fail: "+row.id,Native950AgilityFailure.NONE,row.fail);
            seen.add(row.id);
        }
        assertEquals("every shortcut of the table is present",expected.keySet(),seen);
    }

    @Test public void everyTableRowKeepsItsPinnedIdentityAndReachableEndpoints() {
        for(Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES) {
            assertNotNull("course metadata for "+row.id,Native950AgilityCourses.course(row.course));
            assertTrue("level for "+row.id,row.level>=1&&row.level<=99);
            assertTrue("xp for "+row.id,row.xp>=0);
            assertNotEquals("entry equals end for "+row.id,row.entry.toString(),row.end.toString());
            assertEquals("last hop for "+row.id,row.end.toString(),row.path.get(row.path.size()-1).toString());
        }
    }
}
