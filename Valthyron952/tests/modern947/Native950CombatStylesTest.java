package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;
import io.netty.channel.embedded.EmbeddedChannel;import java.util.*;import org.junit.*;import static org.junit.Assert.*;
public class Native950CombatStylesTest {
 EmbeddedChannel channel;Player p;NPC npc;Native950MeleeCombat combat;boolean adjacent,line=true;int follows;
 @Before public void setup(){channel=new EmbeddedChannel();p=Player.createNative950("style-test",new WorldTile(3217,3258,0),channel);p.setActive(true);p.setIndex(1);
  npc=NPC.createNative950(12353,new WorldTile(3222,3258,0),1);npc.setIndex(1);
  Native950CombatStyles.Profile style=new Native950CombatStyles.Profile(Native950CombatStyles.NECROMANCY,Skills.NECROMANCY,1,4,6,-1,-1,0,0,114,false);
  combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Access(){
   public void activate(NPC n){}public boolean player(Player v){return v==p;}public boolean npc(NPC n){return n==npc;}
   public boolean clear(WorldTile t){return true;}public boolean reach(Entity a,Entity b){return adjacent;}
   public boolean rangedReach(Player a,NPC b,int range){return line;}public boolean approach(Player a,NPC b){return true;}
   public boolean follow(NPC n,WorldTile t){follows++;return true;}
  },new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}
   // r6 combatmath: creature hits are rolled in LIFE POINTS now (0..100 LP for this legacy maxHit-10 row); the
   // generic player path still rolls old-HP units. "1" was the legacy unit, so the creature lands its 100 LP.
   public int damage(int max){return max>=100?100:1;}},
    v->new Native950MeleeCombat.Loadout(0,0,0,4,-1,-1,style));
  combat.attach(p);combat.register(npc,new Native950NpcCombatProfile(12353,1,1,50,1,1,10,4,1,4,-1,-1,-1,0,0));
 }
 @After public void close(){combat.clear();channel.finishAndReleaseAll();}
 void tick(){combat.beforeMovement();combat.afterMovement();}
 @Test public void rangedHitDoesNotGiveNpcMeleeReach(){assertNull(combat.attack(p,npc));tick();assertEquals("ranged launch is not impact",50,npc.getHitpoints());for(int i=0;i<Native950CombatProjectiles.ticks(p,npc);i++)tick();assertTrue("Ranged basic hit lands outside melee reach",npc.getHitpoints()<50);assertEquals(100,p.getHitpoints());tick();assertTrue(follows>0);}
 @Test public void blockedLineOfSightCannotDamage(){line=false;assertNull(combat.attack(p,npc));tick();assertEquals(50,npc.getHitpoints());}
 @Test public void npcRetaliatesOnceAdjacent(){combat.attack(p,npc);tick();adjacent=true;tick();assertEquals(91,p.getHitpoints());}
 @Test public void equippedAmmoCannotConsumeAnotherSlotOrMoreThanItsStack(){
  Native950ItemCatalog catalog=new Native950ItemCatalog(Arrays.asList(new Native950ItemCatalog.Entry(882,"Bronze arrow",true,new String[]{null,"Equip",null,null,"Drop"},13,2)));
  Native950Containers containers=new Native950Containers(p,catalog);p.getEquipment().getItems().set(13,new Item(882,2));
  assertFalse(containers.consumeEquipment(13,884,1));assertFalse(containers.consumeEquipment(13,882,3));
  assertTrue(containers.consumeEquipment(13,882,1));assertEquals(1,p.getEquipment().getItem(13).getAmount());
  assertTrue(containers.consumeEquipment(13,882,1));assertNull(p.getEquipment().getItem(13));assertFalse(containers.consumeEquipment(13,882,1));
 }
}
