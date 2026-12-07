package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/**
 * SKILLS11 agility tables against the current RS3 wiki:
 * "Shortcuts" (List of current shortcuts: level / XP per obstacle), "Ape Atoll Agility Course" (45/45/45/65/105/105 +
 * 205 = 615, level 48 unboostable), "Werewolf Agility Course" (5 x 18, 3 x 27, 22, 35, 258, Give-stick 264 = 750),
 * "Agility Pyramid" #Course (271 / 248 / 148 / 90 / 743 = 1,500) and the agile legs/top perfect-lap rule.
 */
public final class Native950AgilitySkills11TablesTest {
    private final EmbeddedChannel channel=new EmbeddedChannel();
    private final Player player=Player.createNative950("agility11test",new WorldTile(2755,2742,0),channel);
    @After public void cleanup(){channel.finishAndReleaseAll();}

    private static List<Native950AgilityCourses.Obstacle> rows(int course){
        List<Native950AgilityCourses.Obstacle> out=new ArrayList<>();
        for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES)if(r.course==course)out.add(r);
        return out;
    }

    /** Shortcuts table: {object id, Agility level, XP}. */
    private static final double[][] SHORTCUTS={
        {77570,12,7.5},{77572,12,7.5},{127964,15,7.5},{127966,15,7.5},{77423,22,8.5},{19849,25,1},{29099,29,0},{10536,32,1.3},
        {68953,37,0},{68954,37,0},{9303,41,8},{5906,42,0},{77052,43,0},{9304,43,8},{9305,44,8},{3931,45,0},{3932,45,0},
        {9306,47,8},{9322,48,0},{9324,48,0},{2290,49,7.5},{96784,52,0},{9307,58,0},{9308,58,0},{2317,67,5.5},{2318,67,5.5},
        {112525,72,0},{64294,73,0},{64295,73,0},{47233,86,6},{47234,86,6},{47235,86,6},{47237,90,6},{91472,92,0},
        {241,8,0},{244,8,0},{251,36,0},{215,39,0},{216,39,0},{17048,39,0},{20056,18,1},{99391,74,0},{99423,74,0},
    };

    @Test public void newShortcutRowsCarryTheWikiLevelAndExperience(){
        Map<Integer,double[]> wiki=new HashMap<>();for(double[] r:SHORTCUTS)wiki.put((int)r[0],r);
        Set<String> skills11=new HashSet<>();
        for(String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11-950.tsv"))skills11.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]);
        int n=0;Set<Integer> seen=new HashSet<>();
        for(Native950AgilityCourses.Obstacle row:rows(Native950AgilityCourses.SHORTCUT)){
            if(!skills11.contains(row.id+"@"+row.x+","+row.y+","+row.plane))continue;
            double[] w=wiki.get(row.id);
            assertNotNull("unexpected shortcut "+row.id,w);
            assertEquals("level "+row.id,row.id==244&&row.y!=3180?53:(int)w[1],row.level);
            assertEquals("xp "+row.id,w[2],row.xp,1e-9);
            assertEquals(-1,row.stage);assertEquals(Native950AgilityFailure.NONE,row.fail);
            n++;seen.add(row.id);
        }
        assertEquals(62+14+2,n);
        assertEquals(wiki.keySet(),seen);
    }

    @Test public void apeAtollLapIs615AndLevel48CannotBeBoosted(){
        int c=Native950AgilityCourses.APE_ATOLL;
        double xp=0;for(int s=0;s<=5;s++)xp+=Native950AgilityCourses.complete(player,c,s);
        assertEquals(615,xp,1e-9);
        assertEquals(1,Native950AgilityProgress.laps(player,c));
        for(Native950AgilityCourses.Obstacle r:rows(c)){assertEquals(48,r.level);assertFalse("48 is not boostable",r.boostable);}
        assertEquals(70,Native950AgilityCourses.course(c).noFail);
        // A skipped obstacle loses the 205 bonus.
        xp=0;for(int s:new int[]{0,1,2,4,5})xp+=Native950AgilityCourses.complete(player,c,s);
        assertEquals(45+45+45+105+105,xp,1e-9);
        assertEquals(1,Native950AgilityProgress.laps(player,c));
    }

    @Test public void werewolfObstaclesPay486AndTheTrainerPays264(){
        int c=Native950AgilityCourses.WEREWOLF;
        double[] perStage={18,18,18,18,18,27,27,27,22,35,258};
        double sum=0;for(double v:perStage)sum+=v;
        assertEquals(486,sum,1e-9);
        assertEquals(750,sum+Native950AgilitySkills11.STICK_XP,1e-9);
        for(int s=0;s<=10;s++)for(Native950AgilityCourses.Obstacle r:rows(c))if(r.stage==s){assertEquals("stage "+s,perStage[s],r.xp,1e-9);assertEquals(60,r.level);}
        // Stage 0 throws the stick into the world; the ordered lap from stage 1 is arithmetic only.
        Native950AgilityCourses.stage(player,c,0);
        double xp=0;for(int s=1;s<=10;s++)xp+=Native950AgilityCourses.complete(player,c,s);
        assertEquals(486-18,xp,1e-9);
        assertEquals(1,Native950AgilityProgress.laps(player,c));
        assertArrayEquals(new double[]{180,160,140},Native950AgilitySkills11.DEATHSLIDE_FALL_XP,1e-9);
        for(Native950AgilityCourses.Obstacle r:rows(c))
            assertEquals("only the deathslide fails",r.stage==10?Native950AgilityFailure.PASS_REDUCED:Native950AgilityFailure.NONE,r.fail);
    }

    @Test public void agilityPyramidAscentIs1500(){
        double obstacles=0;int doorways=0;
        Set<String> once=new HashSet<>();
        for(Native950AgilityCourses.Obstacle r:rows(Native950AgilityCourses.PYRAMID)){
            assertEquals(30,r.level);
            // Several placements carry one crossing (ledge halves, doorway pair): count each crossing once.
            if(once.add(r.entry+">"+r.end))obstacles+=r.xp;
            if(r.id==10855||r.id==10856)doorways++;
        }
        int stones=0;for(int[] b:Native950AgilitySkills11.BLOCKS)if(b[5]==1)stones++;
        assertEquals(5,stones);assertEquals(7,Native950AgilitySkills11.BLOCKS.length);
        assertEquals(2,doorways);
        assertEquals(1500,obstacles+stones*18,1e-9);
    }

    @Test public void pyramidFallsLandOneLevelDown(){
        assertEquals(1,Native950AgilitySkills11.pyramidLevel(new WorldTile(3354,2840,1)));
        assertEquals(4,Native950AgilitySkills11.pyramidLevel(new WorldTile(3041,4696,2)));
        assertEquals(5,Native950AgilitySkills11.pyramidLevel(new WorldTile(3042,4697,3)));
        assertEquals(3,Native950AgilitySkills11.pyramidBelow(4).getPlane());
        assertEquals(0,Native950AgilitySkills11.pyramidBelow(1).getPlane());
    }

    @Test public void onlyPerfectAdvancedLapsCountTowardsTheAgileSet(){
        int g=Native950AgilityCourses.GNOME_ADVANCED,slot=Native950AgilityProgress.PERFECT_GNOME_ADVANCED;
        Native950AgilitySkills11.perfectLap(player,g,true);
        assertEquals(1,Native950AgilityProgress.laps(player,slot));
        Native950AgilitySkills11.noteFailure(player,g);
        assertTrue(Native950AgilitySkills11.failedThisLap(player,g));
        Native950AgilityCourses.clear(player,g);
        assertFalse("a finished or broken lap clears the failure",Native950AgilitySkills11.failedThisLap(player,g));
        Native950AgilitySkills11.perfectLap(player,g,false);
        assertEquals(1,Native950AgilityProgress.laps(player,slot));
        assertEquals(250,Native950AgilitySkills11.PERFECT_LAPS);
    }

    @Test public void lapCounterSaveBlockStaysBackwardCompatible(){
        assertEquals(24,Native950AgilityProgress.SLOTS); // SKILLS11P2 agility: 16 -> 24 (flags, Dorgesh-Kaan)
        assertTrue("the saved block is at most 64 bytes",Native950AgilityProgress.SLOTS*2<=64);
        Native950AgilityProgress.set(player,Native950AgilityProgress.BRAWLING_USES,12);
        assertEquals(12,Native950AgilityProgress.snapshot(player)[Native950AgilityProgress.BRAWLING_USES]);
    }

    /** Brimhaven Agility Arena #Obstacles: {object id, level, XP}. */
    @Test public void brimhavenArenaObstaclesCarryTheWikiLevelAndExperience(){
        Map<Integer,double[]> wiki=new HashMap<>();
        for(double[] r:new double[][]{{3565,1,8},{3566,1,20},{3553,1,12},{3557,1,12},{3559,1,16},{3561,1,16},{3570,1,6},{3571,1,6},{3572,1,6},
                {3578,1,18},{3564,1,14},{3551,1,10},{3583,20,22},{3617,1,0}})wiki.put((int)r[0],r);
        int n=0;
        for(Native950AgilityCourses.Obstacle r:rows(Native950AgilityCourses.BRIMHAVEN)){
            double[] w=wiki.get(r.id);assertNotNull("unexpected arena row "+r.id,w);
            assertEquals("level "+r.id,(int)w[1],r.level);assertEquals("xp "+r.id,w[2],r.xp,1e-9);n++;
        }
        assertEquals(63,n);
        assertArrayEquals(new double[]{24,26,0,28,30},Native950AgilityArena.HAZARD_XP,1e-9);
        assertArrayEquals(new int[]{20,20,1,40,40},Native950AgilityArena.HAZARD_LEVEL);
        assertEquals(14,Native950AgilityArena.HAZARDS.length);
        assertEquals(24,Native950AgilityArena.DISPENSERS.size());
        assertEquals(6,Native950AgilityArena.UNSAFE_LANES.size()*2);
        int[][] xp=Native950AgilityArena.XP_OFFERS;
        assertEquals(240,xp[0][1]);assertEquals(2480,xp[1][1]);assertEquals(28000,xp[2][1]);assertEquals(320000,xp[3][1]);
        for(long w=0;w<500;w++)assertFalse("the arrow never stays",Native950AgilityArena.active(w).matches(Native950AgilityArena.active(w+1)));
    }

    @Test public void extendedLapSlotsRoundTripAndLegacySavesKeepTheirBytes() throws Exception {
        int[] legacy=new int[Native950AgilityProgress.SLOTS];legacy[4]=7;
        assertEquals(9,Native950AgilityProgress.encodedSlots(legacy));
        Native950AgilityProgress.restore(player,legacy);
        byte[] before=Native950SkillProgress.capture(player).encode();
        int[] extended=legacy.clone();extended[Native950AgilityProgress.PERFECT_GNOME_ADVANCED]=250;extended[Native950AgilityProgress.BRAWLING_USES]=3;
        assertEquals(16,Native950AgilityProgress.encodedSlots(extended));
        Native950AgilityProgress.restore(player,extended);
        byte[] after=Native950SkillProgress.capture(player).encode();
        assertEquals("seven more shorts",before.length+14,after.length);
        Native950SkillProgress decoded=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(after)));
        assertArrayEquals(extended,decoded.agilityLaps());
    }

    @Test public void failureModesParse(){
        assertEquals(Native950AgilityFailure.FALL,Native950AgilityFailure.mode("FALL"));
        assertEquals(Native950AgilityFailure.PASS_REDUCED,Native950AgilityFailure.mode("PASS_REDUCED"));
        assertTrue(Native950AgilityFailure.passesAnyway(Native950AgilityFailure.PASS_REDUCED));
        assertFalse(Native950AgilityFailure.passesAnyway(Native950AgilityFailure.FALL));
    }
}
