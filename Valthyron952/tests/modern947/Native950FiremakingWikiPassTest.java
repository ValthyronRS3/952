package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.network.modern.Native950GameTransport;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * 26 Sep 2026 Firemaking wiki pass: the corrected table values and the cache-free rules of the new features
 * (protean bands, fire-spirit clue fractions, portable brazier save roll, reborn phoenix window, reward multiplier).
 * The cache-bound behaviour is driven end to end by Native950FiremakingAcceptance's wikiPass stage.
 */
public final class Native950FiremakingWikiPassTest {
    private EmbeddedChannel channel;
    private Player player;

    @Before public void setup() {
        channel=new EmbeddedChannel(new Native950GameTransport(()->0,()->0,Thread.currentThread()));
        player=Player.createNative950("fm-wiki-test",new WorldTile(3217,3258,0),channel);
        player.setActive(true);
        player.getSkills().setXpWithoutRefresh(Skills.FIREMAKING,Skills.getXPForLevel(Skills.FIREMAKING,99));
        player.getSkills().setLevelWithoutRefresh(Skills.FIREMAKING,99);
    }
    @After public void cleanup() { channel.finishAndReleaseAll(); }

    @Test public void itemPagesWinOverTheSummaryTables() {
        assertEquals(75,Native950FiremakingCatalog.row(13567).level);          // Cursed magic logs page (Firemaking table: 82)
        assertEquals(75,Log.CURSED_MAGIC.getLevel());
        assertEquals(303.5,Native950FiremakingCatalog.row(21600).lightXp,1e-9); // Blisterwood logs page (tables: 303.8)
        assertEquals(303.5,Log.BLISTERWOOD.getExperience(),1e-9);
        assertEquals(180,Native950FiremakingCatalog.row(40285).bonfireXp,1e-9); // Acadia logs page (Bonfire table: 167.6)
        assertEquals(180,Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(40285),47),1e-9);
        assertEquals(434.3,Native950FiremakingCatalog.row(29556).lightXp,1e-9); // Elder logs page (tables: 450)
        assertEquals(135,Native950FiremakingCatalog.row(1517).lightXp,1e-9);    // Maple logs page (tables: 135.5)
    }

    @Test public void proteanLogsFollowThePublishedBands() {
        double[][] line={{1,70},{14,70},{15,105},{30,157.4},{35,183.6},{42,218.6},{45,236.2},{50,275.6},{58,338.6},{60,354.2},{75,531.6},{81,531.6},{82,760},{110,760}};
        for(double[] row:line) assertEquals("line "+row[0],row[1],Native950ProteanLogs.lineExperience((int)row[0]),1e-9);
        double[][] bonfire={{1,70},{30,183.7},{45,305},{60,455},{74,455},{75,542.5},{82,787.5},{99,787.5}};
        for(double[] row:bonfire) assertEquals("bonfire "+row[0],row[1],Native950ProteanLogs.bonfireExperience((int)row[0]),1e-9);
        assertEquals(8,Native950Bonfire.interval(Log.PROTEAN));
        assertEquals(787.5,Native950Bonfire.baseExperience(player,Log.PROTEAN),1e-9);
    }

    @Test public void fireSpiritCluesUseThePublishedFractions() {
        int[] seen={0};
        assertEquals(Native950FireSpirit.EASY,Native950FireSpirit.clue(player,Log.MAPLE,n -> {seen[0]=n;return 0;}));
        assertEquals(257,seen[0]);
        assertEquals(0,Native950FireSpirit.clue(player,Log.MAPLE,n -> 1));
        assertEquals(Native950FireSpirit.MEDIUM,Native950FireSpirit.clue(player,Log.EUCALYPTUS,n -> {seen[0]=n;return 1;}));
        assertEquals(258,seen[0]);
        assertEquals(Native950FireSpirit.HARD,Native950FireSpirit.clue(player,Log.YEW,n -> 5));
        assertEquals(0,Native950FireSpirit.clue(player,Log.YEW,n -> 6));
        assertEquals(Native950FireSpirit.ELITE,Native950FireSpirit.clue(player,Log.ELDER,n -> 3));
        assertEquals(0,Native950FireSpirit.clue(player,Log.NORMAL,n -> 0));
        assertEquals(0,Native950FireSpirit.clue(player,Log.DRIFTWOOD,n -> 0));
        assertEquals(0,Native950FireSpirit.clue(player,null,n -> 0));
    }

    @Test public void theMainTableIsTheWholePublishedTable() {
        assertEquals(32,Native950FireSpirit.MAIN.length);
        assertEquals(4,Native950FireSpirit.CHARMS.length);
        boolean coins=false,ashes=false;
        for(int[] row:Native950FireSpirit.MAIN) {
            assertTrue(row[1]>=1&&row[2]>=row[1]&&row[3]>0);
            if(row[0]==995)coins=row[1]==50&&row[2]==2200;
            if(row[0]==592)ashes=row[1]==1&&row[2]==6;
        }
        assertTrue("coins 50-2200",coins);
        assertTrue("ashes 1-6",ashes);
        assertEquals(1.0,Native950FiremakingBoosts.spiritRewardMultiplier(player),1e-9);
    }

    @Test public void brazierSaveAndPhoenixWindows() {
        assertTrue(Native950PortableBrazier.savesLog(player,0));
        assertTrue(Native950PortableBrazier.savesLog(player,9));
        assertFalse(Native950PortableBrazier.savesLog(player,10));
        assertFalse("no familiar, no second log",Native950FiremakingBoosts.doubleLog(player,0));
        assertEquals(0,Native950FiremakingBoosts.brawlingCharges(player));
        assertEquals(0,Native950FiremakingBoosts.firelighterTicks(player));
    }
}
