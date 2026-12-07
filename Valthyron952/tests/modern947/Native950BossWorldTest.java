package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public final class Native950BossWorldTest {
    @Test public void approvedSuppressionsAreExactTilesAndKeepAuthenticRex() {
        Native950BSysStanding module=new Native950BSysStanding();
        assertEquals(6,module.standing().size());
        for(Native950BossStanding.Row row:module.standing()) {
            assertEquals(Native950BossStanding.Action.SUPPRESS,row.action);
            assertEquals("sys:standing",row.owner);
            assertNotNull(Native950BossStanding.row(row.npcId,row.x,row.y,row.plane));
        }
        assertNull(Native950BossStanding.row(26435,5665,2340,0));
        assertNull(Native950BossStanding.row(6358,4504,5610,0));
    }
    @Test public void areasRespectPlaneAndInclusiveBorders() {
        Native950BossAreas.Area area=Native950BossAreas.union(Native950BossAreas.rect(12,12,10,10,0),Native950BossAreas.rect(20,20,21,21,1));
        assertTrue(area.contains(new WorldTile(10,12,0)));
        assertTrue(area.contains(new WorldTile(21,21,1)));
        assertFalse(area.contains(new WorldTile(10,10,1)));
        assertFalse(area.contains(new WorldTile(19,20,1)));
        assertNull(Native950BossAreas.sourceOf(null,new WorldTile(10,10,0)));
    }
    @Test public void watchReportsEntryExitOnceAndForgetsLogout() {
        EmbeddedChannel channel=new EmbeddedChannel();
        Player player=Player.createNative950("boss-world-watch",new WorldTile(9,10,0),channel);
        final List<Boolean> events=new ArrayList<Boolean>();
        Native950BossAreas.Watch watch=new Native950BossAreas.Watch(Native950BossAreas.rect(10,10,12,12,0),(p,inside)->events.add(inside));
        player.setLocation(new WorldTile(10,10,0));watch.moved(player,9,10,0);
        player.setLocation(new WorldTile(12,12,0));watch.moved(player,10,10,0);
        assertTrue(watch.inside(player));assertEquals(java.util.Arrays.asList(true),events);
        player.setLocation(new WorldTile(12,12,1));watch.moved(player,12,12,0);
        assertFalse(watch.inside(player));assertEquals(java.util.Arrays.asList(true,false),events);
        watch.forget(player);channel.finishAndReleaseAll();
    }
    @Test public void questPolicyEnforcesOnlyImplementedAndReportsUnknown() {
        assertEquals(Native950BossQuestGates.Mode.ENFORCED,Native950BossQuestGates.mode(4));
        assertEquals(Native950BossQuestGates.Mode.ENFORCED,Native950BossQuestGates.mode(113));
        assertFalse(Native950BossQuestGates.satisfied(null,113));
        assertTrue(Native950BossQuestGates.refusal(null,113,"enter").contains("Troll Stronghold"));
        assertFalse(Native950BossQuestGates.satisfied(null,4));
        assertTrue(Native950BossQuestGates.refusal(null,4,"enter").contains("Dragon Slayer"));
        assertTrue(Native950BossQuestGates.satisfied(null,65001));
        assertTrue(Native950BossQuestGates.unknownKeys().contains(65001));
    }
    @Test public void ordinaryDeathHasNoBossOverride() {
        EmbeddedChannel channel=new EmbeddedChannel();
        Player player=Player.createNative950("boss-world-ordinary",new WorldTile(3222,3218,0),channel);
        assertNull(Native950BossDeath.graveTile(player));assertNull(Native950BossDeath.respawnTile(player));
        assertNull(Native950BossDeath.safeDeath(player));assertNull(Native950BossDeath.teleportRefusal(player));
        channel.finishAndReleaseAll();
    }
    @Test public void practiceBattleCannotGrantSafeDeathAfterLeavingArena() {
        EmbeddedChannel channel=new EmbeddedChannel();
        Player player=Player.createNative950("boss-world-practice",new WorldTile(10,10,0),channel);
        Native950BossModule owner=new Native950BossModule(){public String key(){return "test:world-practice";}};
        Native950BossBattle battle=Native950BossBattle.open(owner,null,null,Native950BossAreas.rect(10,10,12,12,0),Native950BossRandom.seeded(1));
        try {
            battle.roster().admit(player);battle.setPractice(true);
            assertEquals(Native950BossDeath.PRACTICE_SAFE,Native950BossDeath.safeDeath(player));
            player.setLocation(new WorldTile(20,20,0));assertNull(Native950BossDeath.safeDeath(player));
        } finally {battle.close();channel.finishAndReleaseAll();}
    }
    @Test public void objectMutationsWaitForTheEndOfCombatPass() {
        Native950BossModule owner=new Native950BossModule(){public String key(){return "test:world-defer";}};
        Native950BossBattle battle=Native950BossBattle.open(owner,null,null,null,Native950BossRandom.seeded(1));
        final List<Integer> steps=new ArrayList<Integer>();
        Native950BossBattle.beginPass();
        try {battle.mutateObject(()->steps.add(1));battle.mutateObject(()->steps.add(2));assertTrue(steps.isEmpty());}
        finally {Native950BossBattle.endPass();battle.close();}
        assertEquals(java.util.Arrays.asList(1,2),steps);
    }
}
