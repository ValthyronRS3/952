package com.rs.game.player.client;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import static org.junit.Assert.*;
/** Selective encounter immobilisation does not inherit stun's consumable/prayer locks. */
public class Native950BossSelectiveStatusTest {
 private Player p;private EmbeddedChannel channel;private long saved;
 @Before public void before(){saved=World.currentTime;World.currentTime=100;channel=new EmbeddedChannel();p=Player.createNative950("selective",new WorldTile(3217,3258,0),channel);p.setActive(true);p.setHitpoints(100);}
 @After public void after(){Native950BossStatus.clearAll(p);World.currentTime=saved;channel.finishAndReleaseAll();}
 private Native950BossStatus.Spec mud(){return new Native950BossStatus.Spec().lockWalk(true).lockAttack(true).lockAbilities(true).freedomClears(false).refusal("You are trapped in mud.");}
 @Test public void selectiveLockAllowsConsumablesPrayerAndTeleport(){Native950BossStatus.apply(p,"mud",1,10,mud());assertNotNull(Native950BossStatus.walkRefusal(p));assertNotNull(Native950BossStatus.attackRefusal(p));for(Native950BossPlayer.AbilityClass a:Native950BossPlayer.AbilityClass.values())assertNotNull(Native950BossPlayer.abilityRefusal(p,a));assertNull(Native950BossStatus.eatRefusal(p));assertNull(Native950BossStatus.actionBarRefusal(p));assertNull(Native950BossStatus.teleportRefusal(p));assertFalse(p.isStunned());assertFalse(Native950BossStatus.timeStopped(p));}
 @Test public void attackAndWalkOnlyLocksAllowSelfTargetDefensives(){Native950BossStatus.apply(p,"mud",1,10,new Native950BossStatus.Spec().lockWalk(true).lockAttack(true));assertNotNull(Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.ALL));assertNotNull(Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.MOBILITY));assertNull(Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.DEFENSIVE));}
 @Test public void freedomClearsOnlyOptInEffectsAndCombatBinds(){Native950BossStatus.apply(p,"mud",1,10,mud());Native950BossStatus.apply(p,"cleanse",1,10,new Native950BossStatus.Spec().freedomClears(true));Native950BossStatus.bind(p,20);Native950BossStatus.freedom(p);assertEquals(1,Native950BossStatus.stacks(p,"mud"));assertEquals(0,Native950BossStatus.stacks(p,"cleanse"));Native950BossStatus.clear(p,"mud");assertNull(Native950BossStatus.walkRefusal(p));}
 @Test public void clearingMudKeepsIndependentTimeStopAndBind(){Native950BossStatus.bind(p,20);Native950BossStatus.freeze(p,5);Native950BossStatus.apply(p,"mud",1,10,mud());Native950BossStatus.clear(p,"mud");assertNotNull(Native950BossStatus.eatRefusal(p));assertNotNull(Native950BossStatus.walkRefusal(p));Native950BossStatus.endFreeze(p);assertNull(Native950BossStatus.eatRefusal(p));assertNotNull(Native950BossStatus.walkRefusal(p));}
 @Test public void expiryUsesExactTickWithoutWaitingForStatusSweep(){Native950BossStatus.apply(p,"mud",1,10,mud());World.currentTime=109;assertNotNull(Native950BossStatus.attackRefusal(p));World.currentTime=110;assertNull(Native950BossStatus.attackRefusal(p));assertNull(Native950BossStatus.walkRefusal(p));assertNull(Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.ALL));Native950BossStatus.tick();assertEquals(0,Native950BossStatus.stacks(p,"mud"));}
 @Test public void endingTimeStopPreservesLongerIndependentNativeStun(){Native950BossStatus.freeze(p,2);long nativeUntil=p.getStunDelay()+12000;p.setStunDelay(nativeUntil);Native950BossStatus.endFreeze(p);assertEquals(nativeUntil,p.getStunDelay());assertFalse(Native950BossStatus.timeStopped(p));}
 @Test public void repeatedCombatStunExtendsBothClocks(){Native950BossStatus.stun(p,2);long first=p.getStunDelay();Native950BossStatus.stun(p,20);assertTrue(p.getStunDelay()>=first+10000);}
 @Test public void freedomCannotEndUnavoidableTimeStop(){Native950BossStatus.freeze(p,10);Native950BossStatus.freedom(p);assertTrue(Native950BossStatus.timeStopped(p));assertNotNull(Native950BossStatus.eatRefusal(p));}
}
