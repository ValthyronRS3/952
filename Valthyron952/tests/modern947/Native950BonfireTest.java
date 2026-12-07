package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.network.modern.Native950GameTransport;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Collections;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Pure bonfire logic: the experience table and its published level endpoints, the per-log cadence,
 * the multi-player group bonus and the life-point boost with its saved state. No cache is opened;
 * every value comes from resources/native950/firemaking-logs-950.tsv.
 */
public final class Native950BonfireTest {
    private EmbeddedChannel channel;
    private Player player;
    private final WorldObject fire=new WorldObject(70755,10,0,3217,3258,0);
    private final WorldObject otherFire=new WorldObject(70757,10,0,3219,3258,0);

    @Before public void setup() {
        channel=new EmbeddedChannel(new Native950GameTransport(()->0,()->0,Thread.currentThread()));
        player=Player.createNative950("bonfire-test",new WorldTile(3217,3258,0),channel);
        player.setActive(true);
        level(110);
        Native950Bonfire.forget(player);
        player.setLastBonfire(0);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }
    private void level(int value) {
        player.getSkills().setXpWithoutRefresh(Skills.FIREMAKING,Skills.getXPForLevel(Skills.FIREMAKING,value));
        player.getSkills().setLevelWithoutRefresh(Skills.FIREMAKING,value);
    }
    private static Native950FiremakingCatalog.Row row(int itemId) { return Native950FiremakingCatalog.row(itemId); }

    @Test public void everyRowCarriesItsWikiCadence() {
        assertEquals(11,Native950Bonfire.interval(Log.NORMAL));
        assertEquals(11,Native950Bonfire.interval(Log.ACHEY));
        assertEquals(7,Native950Bonfire.interval(Log.OAK));
        assertEquals(7,Native950Bonfire.interval(Log.WILLOW));
        assertEquals(6,Native950Bonfire.interval(Log.TEAK));
        assertEquals(6,Native950Bonfire.interval(Log.MAPLE));
        assertEquals(6,Native950Bonfire.interval(Log.ELDER));
        assertEquals(6,Native950Bonfire.interval(Log.ETERNAL_MAGIC));
        assertEquals(Native950Bonfire.DEFAULT_INTERVAL,Native950Bonfire.interval(null));
    }

    @Test public void bonfireExperienceIsItsOwnTableNotTheLightingValue() {
        assertEquals(50,row(1511).bonfireXp,1e-9);
        assertEquals(40,row(1511).lightXp,1e-9);
        assertEquals(85,row(1521).bonfireXp,1e-9);
        assertEquals(449,row(29556).bonfireXp,1e-9);
        assertEquals(434.3,row(29556).lightXp,1e-9);
        assertEquals(553,row(58250).bonfireXp,1e-9);
    }

    @Test public void onlyThePublishedEndpointsScaleWithLevel() {
        assertEquals(141,Native950Bonfire.baseExperience(row(1517),45),1e-6);
        assertEquals(141,Native950Bonfire.baseExperience(row(1517),1),1e-6); // Clamped below the requirement.
        assertEquals(158,Native950Bonfire.baseExperience(row(1517),72),0.5);
        assertEquals(175,Native950Bonfire.baseExperience(row(1517),99),1e-6);
        assertEquals(175,Native950Bonfire.baseExperience(row(1517),110),1e-6);
        assertEquals(220,Native950Bonfire.baseExperience(row(1515),60),1e-6);
        assertEquals(259.8,Native950Bonfire.baseExperience(row(1515),99),1e-6);
        // 26 Sep 2026 wiki pass: the Acadia logs page publishes a flat bonfirexp = 180 and the item page wins
        // over the Bonfire table's 167.6, so acadia no longer scales (was 167.6 at 47 -> 180 at 99).
        assertEquals(180,Native950Bonfire.baseExperience(row(40285),47),1e-6);
        assertEquals(180,Native950Bonfire.baseExperience(row(40285),99),1e-6);
        for(int level=1;level<=110;level++) {
            assertEquals(50,Native950Bonfire.baseExperience(row(1511),level),1e-9);
            assertEquals(309.5,Native950Bonfire.baseExperience(row(1513),level),1e-9);
        }
    }

    @Test public void groupBonusIsOnePerCentPerExtraPlayerCappedAtFour() {
        assertEquals(1.00,Native950Bonfire.groupMultiplier(1),1e-9);
        assertEquals(1.01,Native950Bonfire.groupMultiplier(2),1e-9);
        assertEquals(1.02,Native950Bonfire.groupMultiplier(3),1e-9);
        assertEquals(1.03,Native950Bonfire.groupMultiplier(4),1e-9);
        assertEquals(1.04,Native950Bonfire.groupMultiplier(5),1e-9);
        assertEquals(1.04,Native950Bonfire.groupMultiplier(40),1e-9);
        assertEquals(1.00,Native950Bonfire.groupMultiplier(0),1e-9);
    }

    @Test public void boostSizeIsATenthOfAPerCentPerTwoLevelsCappedAt56() {
        level(1);assertEquals(1,Native950Bonfire.boostTenths(player));
        level(9);assertEquals(5,Native950Bonfire.boostTenths(player));
        level(50);assertEquals(26,Native950Bonfire.boostTenths(player));
        level(99);assertEquals(50,Native950Bonfire.boostTenths(player));
        level(110);assertEquals(56,Native950Bonfire.boostTenths(player));
        assertEquals(Native950Bonfire.MAX_BOOST_TENTHS,Native950Bonfire.boostTenths(player));
    }

    @Test public void fiveLogsOfOneTypeGrantTheBoostAndAFourthDoesNot() {
        for(int i=0;i<4;i++)Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        assertEquals(0,player.getLastBonfire());
        Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        assertEquals(6*100,player.getLastBonfire());
        assertEquals(0.056,Native950Bonfire.boostFraction(player),1e-9);
    }

    @Test public void aBonfireDoesNotRefreshItsOwnBoostButABetterLogStillExtendsIt() {
        for(int i=0;i<8;i++)Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        assertEquals(6*100,player.getLastBonfire());
        player.setLastBonfire(300); // Three minutes left of the normal-log boost.
        for(int i=0;i<5;i++)Native950Bonfire.addedLog(player,Log.MAGIC,fire);
        assertEquals(60*100,player.getLastBonfire());
        // A shorter log never cuts a longer running boost short.
        for(int i=0;i<5;i++)Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        assertEquals(60*100,player.getLastBonfire());
    }

    @Test public void mixingLogTypesOrFiresRestartsTheRun() {
        for(int i=0;i<4;i++)Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        Native950Bonfire.addedLog(player,Log.OAK,fire);
        assertEquals(0,player.getLastBonfire());
        for(int i=0;i<4;i++)Native950Bonfire.addedLog(player,Log.OAK,fire);
        assertEquals(12*100,player.getLastBonfire());
        player.setLastBonfire(0);Native950Bonfire.forget(player);
        for(int i=0;i<4;i++)Native950Bonfire.addedLog(player,Log.NORMAL,fire);
        Native950Bonfire.addedLog(player,Log.NORMAL,otherFire);
        assertEquals(0,player.getLastBonfire());
    }

    @Test public void snapshotAndRestoreCarryTheFrozenPercentageAndDuration() {
        for(int i=0;i<5;i++)Native950Bonfire.addedLog(player,Log.ELDER,fire);
        assertEquals(66*100,player.getLastBonfire());
        long[] saved=Native950Bonfire.snapshot(player);
        assertEquals(56,saved[1]);
        assertEquals(66,saved[2]);
        assertTrue(saved[0]>System.currentTimeMillis());
        Native950Bonfire.forget(player);player.setLastBonfire(0);
        level(1); // The saved percentage is frozen: a level change must not alter a running boost.
        Native950Bonfire.restore(player,saved);
        assertTrue(player.getLastBonfire()>66*100-10&&player.getLastBonfire()<=66*100);
        assertEquals(0.056,Native950Bonfire.boostFraction(player),1e-9);
    }

    @Test public void restoreRejectsEverythingOutsideThePublishedRange() {
        long now=System.currentTimeMillis();
        for(long[] bad:new long[][]{null,new long[0],new long[3],
                {now+60000,0,60},{now+60000,57,60},{now+60000,50,0},
                {now+60000,50,Native950Bonfire.MAX_BOOST_MINUTES+1},{now-1,50,60}}) {
            Native950Bonfire.forget(player);player.setLastBonfire(0);
            Native950Bonfire.restore(player,bad);
            assertEquals(0,player.getLastBonfire());
        }
    }

    @Test public void savedProgressCarriesTheBoostThroughVersionFive() throws Exception {
        for(int i=0;i<5;i++)Native950Bonfire.addedLog(player,Log.MAGIC,fire);
        long[] saved=Native950Bonfire.snapshot(player);
        Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.<Native950Farming.Plot>emptyList(),
                0,0,false,new int[2],0,new boolean[12],new int[2],new int[0],
                Native950SkillProgress.V5.create().bonfireBoost(saved));
        byte[] encoded=progress.encode();
        Native950SkillProgress decoded=Native950SkillProgress.decode(
                new java.io.DataInputStream(new java.io.ByteArrayInputStream(encoded)));
        assertArrayEquals(saved,decoded.bonfireBoost());
        // Versions 1 to 4 stay readable and simply carry no boost.
        assertArrayEquals(new long[3],Native950SkillProgress.EMPTY.bonfireBoost());
    }

    @Test public void anImpossibleSavedExpiryDecodesAsNoBoostRatherThanRefusingTheCharacter() {
        long absurd=System.currentTimeMillis()+365L*24*3600*1000;
        Native950SkillProgress progress=new Native950SkillProgress(new int[128],new int[64],Collections.<Native950Farming.Plot>emptyList(),
                0,0,false,new int[2],0,new boolean[12],new int[2],new int[0],
                Native950SkillProgress.V5.create().bonfireBoost(new long[]{absurd,50,60}));
        assertArrayEquals(new long[3],progress.bonfireBoost());
    }

    @Test public void theLogTableAndTheLogEnumCannotDriftApart() {
        java.util.Set<Integer> seen=new java.util.HashSet<Integer>();
        for(Native950FiremakingCatalog.Row row:Native950FiremakingCatalog.rows()) {
            assertTrue("duplicate row "+row.itemId,seen.add(row.itemId));
            Log log=Log.forId(row.itemId);
            assertNotNull("no Log enum row for "+row.itemId,log);
            assertEquals(row.name,row.level,log.getLevel());
            assertEquals(row.name,row.lightXp,log.getExperience(),1e-9);
            assertEquals(row.name,row.fireObjectId,log.getFireId());
            assertEquals(row.name,row.burnTicks()*600,log.getLife());
            assertEquals(row.name,row.boostMinutes,log.getBoostTime());
            assertTrue(row.name,row.bonfireXp>0&&row.boostMinutes>0&&row.burnSeconds>0);
        }
        for(int excluded:new int[]{3239,42297,2511,53457})
            assertNull("excluded item admitted: "+excluded,Native950FiremakingCatalog.row(excluded));
    }
}
