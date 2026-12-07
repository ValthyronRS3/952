package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import static org.junit.Assert.*;

/** Progress and recharge remain attached to the owning character/session. */
public class Native950AbilityProgressTest {
 private EmbeddedChannel channel;private Player player;
 @Before public void setup(){channel=new EmbeddedChannel();player=Player.createNative950("ability-progress",new WorldTile(3217,3258,0),channel);player.setActive(true);Native950Abilities.attach(player);}
 @After public void close(){Native950Abilities.close(player);channel.finishAndReleaseAll();}
 @Test public void progressSurvivesFeatureCheckpointAndFreshSession(){
  assertTrue(Native950AbilityUnlocks.grant(player,"greater_fury"));
  assertFalse(Native950AbilityUnlocks.grant(player,"greater_fury"));
  Native950AbilityUnlocks.setCounter(player,"necro_combat_xp",123456789L);
  Native950FeatureState saved=Native950FeatureState.stored(player);
  EmbeddedChannel next=new EmbeddedChannel();Player other=Player.createNative950("ability-progress",new WorldTile(3217,3258,0),next);
  try{saved.commit(other);assertTrue(Native950AbilityUnlocks.has(other,"greater_fury"));assertEquals(123456789L,Native950AbilityUnlocks.counter(other,"necro_combat_xp"));assertFalse(Native950AbilityUnlocks.has(other,"magma_tempest"));}finally{next.finishAndReleaseAll();}
 }
 @Test public void lifeSignKeepsChargesSpentButExplicitResetRecharges(){
  Native950AbilityBook.Ability surge=Native950AbilityBook.byRow(6,2);
  assertTrue(Native950AbilityCharges.cast(player,surge,34));assertEquals(34,Native950OffensiveAbilities.remaining(player,surge));
  Native950Abilities.resurrect(player);assertEquals(34,Native950OffensiveAbilities.remaining(player,surge));
  Native950Abilities.reset(player);assertEquals(0,Native950OffensiveAbilities.remaining(player,surge));
 }
 @Test public void corruptOrUnknownVersionDoesNotInventUnlocks(){
  Native950FeatureState.put(player,Native950AbilityUnlocks.TAG,new byte[]{99,1,1});
  assertFalse(Native950AbilityUnlocks.has(player,"greater_fury"));assertEquals(0,Native950AbilityUnlocks.counter(player,"necro_combat_xp"));
 }
 @Test(expected=IllegalArgumentException.class) public void negativeTalentProgressIsRejected(){Native950AbilityUnlocks.setCounter(player,"necro_combat_xp",-1);}
}
