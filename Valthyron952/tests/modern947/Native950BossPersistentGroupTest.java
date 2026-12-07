package com.rs.game.player.client;
import com.rs.game.WorldTile;
import org.junit.Test;
import static org.junit.Assert.*;
/** Untimed group opt-in keeps the existing instance admission contract. */
public class Native950BossPersistentGroupTest {
 private Native950BossInstanceSpec.Builder builder(boolean timed){
  Native950Instances.Copy c=new Native950Instances.Copy(280,584,8,8,0,0,0,0,0);
  Native950Instances.Template t=timed?Native950Instances.Template.timed("ed-test",new WorldTile(33,9,0),c):new Native950Instances.Template("ed-test",new WorldTile(2273,4681,0),c);
  return Native950BossInstanceSpec.builder("test:ed").template(t).arrival(new WorldTile(2273,4681,0)).exit(new WorldTile(3051,3520,0)).onBuilt(s->{});
 }
 @Test public void standardRoomsRetainOneHour(){Native950BossInstanceSpec s=builder(true).build();assertFalse(s.persistentGroup());assertEquals(6000,s.lifetimeTicks());}
 @Test public void persistentGroupsRetainGroupSettings(){Native950BossInstanceSpec s=builder(true).maxPlayers(3).timerMaxPlayers(3).persistentGroup().build();assertTrue(s.persistentGroup());assertFalse(s.localSolo());assertEquals(3,s.maxPlayers());}
 @Test public void persistentGroupCannotUseSoloLocalLifecycle(){try{builder(false).localSolo().persistentGroup().build();fail();}catch(IllegalArgumentException e){assertTrue(e.getMessage().contains("exclusive"));}}
 @Test public void persistentGroupNeedsReusableScene(){try{builder(false).persistentGroup().build();fail();}catch(IllegalArgumentException e){assertTrue(e.getMessage().contains("timed template"));}}
}
