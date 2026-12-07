package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Section and island-lap arithmetic of the Anachronia Agility Course (RS3 wiki): 52 obstacles at 22
 * experience each, section bonuses 168/518/1,124/1,500 in either direction, 21,736 for the island lap
 * and 28,000 in total; repeating an obstacle does not reset progress.
 */
public final class Native950AgilityAnachroniaTest {
    private final EmbeddedChannel channel=new EmbeddedChannel();
    private final Player player=Player.createNative950("anachroniatest",new WorldTile(5424,2350,0),channel);
    @After public void cleanup(){channel.finishAndReleaseAll();}

    private double section(int section,boolean reversed) {
        int first=Native950AgilityAnachronia.firstObstacle(section),size=Native950AgilityAnachronia.SIZE[section];
        double bonus=0;
        for(int step=0;step<size;step++)
            bonus+=Native950AgilityAnachronia.traverse(player,first+(reversed?size-1-step:step));
        return bonus;
    }

    @Test public void sectionsCoverEveryObstacleExactlyOnce() {
        assertEquals(52,Native950AgilityAnachronia.OBSTACLES);
        int total=0;
        for(int s=0;s<Native950AgilityAnachronia.SECTIONS;s++) {
            assertEquals(total,Native950AgilityAnachronia.firstObstacle(s));
            for(int i=0;i<Native950AgilityAnachronia.SIZE[s];i++) assertEquals("obstacle "+(total+i),s,Native950AgilityAnachronia.section(total+i));
            total+=Native950AgilityAnachronia.SIZE[s];
        }
        assertEquals(Native950AgilityAnachronia.OBSTACLES,total);
        assertEquals(-1,Native950AgilityAnachronia.section(-1));
        assertEquals(-1,Native950AgilityAnachronia.section(52));
    }

    @Test public void sectionLevelsAndBonusesAreTheWikiValues() {
        // Island (id) order G, F, E, D, C, B, A.
        assertArrayEquals(new int[]{30,50,70,85,70,50,30},Native950AgilityAnachronia.LEVEL);
        assertArrayEquals(new int[]{8,6,8,8,8,8,6},Native950AgilityAnachronia.SIZE);
        double[] totals={344,650,1300,1676,1300,694,300};
        for(int s=0;s<Native950AgilityAnachronia.SECTIONS;s++)
            assertEquals("section "+s,totals[s],Native950AgilityAnachronia.SIZE[s]*22+Native950AgilityAnachronia.BONUS[s],1e-9);
        assertEquals(21736,Native950AgilityAnachronia.ISLAND_BONUS,1e-9);
    }

    @Test public void finishingASectionInEitherDirectionPaysItsBonusOnce() {
        assertEquals(168,section(0,false),1e-9);
        assertEquals(0,Native950AgilityAnachronia.sectionProgress(player,0));
        assertEquals(1,Native950AgilityAnachronia.lapProgress(player));
        assertEquals(168,section(0,true),1e-9);
        assertEquals(1,Native950AgilityAnachronia.lapProgress(player));
    }

    @Test public void repeatingAnObstacleNeitherPaysAgainNorResetsProgress() {
        int first=Native950AgilityAnachronia.firstObstacle(2);
        for(int i=0;i<Native950AgilityAnachronia.SIZE[2]-1;i++) assertEquals(0,Native950AgilityAnachronia.traverse(player,first+i),1e-9);
        int progress=Native950AgilityAnachronia.sectionProgress(player,2);
        assertEquals(0,Native950AgilityAnachronia.traverse(player,first),1e-9);
        assertEquals(progress,Native950AgilityAnachronia.sectionProgress(player,2));
        assertEquals(1124,Native950AgilityAnachronia.traverse(player,first+Native950AgilityAnachronia.SIZE[2]-1),1e-9);
    }

    @Test public void islandLapPaysTwentyEightThousandAndResets() {
        int laps=Native950AgilityProgress.laps(player,Native950AgilityCourses.ANACHRONIA);
        double bonus=0;
        for(int s=0;s<Native950AgilityAnachronia.SECTIONS;s++) bonus+=section(s,s%2==1);
        assertEquals(5120+21736,bonus,1e-9);
        assertEquals(28000,bonus+52*22,1e-9);
        assertEquals(0,Native950AgilityAnachronia.lapProgress(player));
        assertEquals(laps+1,Native950AgilityProgress.laps(player,Native950AgilityCourses.ANACHRONIA));
        assertEquals("Without an attached native inventory, the earned pages remain pending.",10,Native950AgilityCodices.pendingPages(player));
    }

    @Test public void resetDropsEverySectionAndTheLapRecord() {
        section(0,false);Native950AgilityAnachronia.traverse(player,Native950AgilityAnachronia.firstObstacle(3));
        Native950AgilityAnachronia.reset(player);
        assertEquals(0,Native950AgilityAnachronia.lapProgress(player));
        for(int s=0;s<Native950AgilityAnachronia.SECTIONS;s++) assertEquals(0,Native950AgilityAnachronia.sectionProgress(player,s));
    }

    @Test public void everyRowOfTheTableIsATwentyTwoExperienceObstacleOfItsSectionsLevel() {
        int[] directions=new int[Native950AgilityAnachronia.OBSTACLES];
        for(Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES) {
            if(row.course!=Native950AgilityCourses.ANACHRONIA) continue;
            assertEquals("experience for "+row.id,22,row.xp,1e-9);
            assertEquals("failure mode for "+row.id,Native950AgilityFailure.PASS_PERCENT5,row.fail);
            int section=Native950AgilityAnachronia.section(row.stage);
            assertEquals("level for "+row.id,Native950AgilityAnachronia.level(section),row.level);
            directions[row.stage]++;
        }
        for(int i=0;i<directions.length;i++) assertEquals("directions for obstacle "+i,2,directions[i]);
    }

    @Test public void theSharedSuccessChartIsTheWikiTwoHundredToTwoHundredForty() {
        assertEquals(200,Native950AgilityAnachronia.SUCCESS_LOW);
        assertEquals(240,Native950AgilityAnachronia.SUCCESS_HIGH);
        // floor(200*(99-30)/98) + floor(240*(30-1)/98) = 140 + 71 = 211 of 255.
        assertEquals(211/255.0,Native950AgilityFailure.chartSuccess(30,200,240),1e-9);
        assertEquals(240/255.0,Native950AgilityFailure.chartSuccess(99,200,240),1e-9);
    }
}
