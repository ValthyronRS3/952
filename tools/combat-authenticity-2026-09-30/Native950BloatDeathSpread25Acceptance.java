package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.World;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Real rapid respawn between native delayed-effect phases must retire the old target life. */
public final class Native950BloatDeathSpread25Acceptance {
 private static int checks;private static void check(boolean b,String why){if(!b)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950World.getInstance().execute(()->{run("Bloat",false);run("Bloat",true);return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Native950BloatDeathSpread25Acceptance "+checks+" real delayed target-life checks");System.exit(0);}
 private static void run(String name,boolean respawn){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;for(int skill:new int[]{Skills.NECROMANCY,Skills.HITPOINTS,Skills.DEFENCE,Skills.MAGIC,Skills.PRAYER})f.level(skill,99);p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));
  Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}public double round(){return 1;}};Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls);c.attach(p);
  NPC n=npc(c,3258),other=npc(c,3257);
  try{Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950GameSettings.set(p,49438,1);Native950ActionBar.command(p,new String[]{"1",name});Native950Abilities.setAdrenaline(p,1000);check(c.attack(p,n)==null,name+" original target acquired");f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pending(p),name+" real native input queued");
   for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++){Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}
   check(!Native950OffensiveAbilities.pending(p),name+" initial cast committed");NPC victim=n;Native950MeleeCombat.Fighter fighter=c.fighters.get(victim);long life=fighter.life;
   if(name.equals("Bloat"))check(Native950NecromancyAbilityExpansion.bloatActive(p,n),"actual Bloat is pending before target death");
   victim.setHitpoints(50);check(c.executionHit(p,victim,50)==50&&victim.isDead(),"Bloat target dies through the actual damage path");
   if(respawn){fighter.fight.retire();check(!c.fighters.containsKey(victim),"Dead source is retired through the actual boss lifecycle");}
   check(c.attack(p,other)==null,"Adjacent spread destination admits the caster");int hp=other.getHitpoints();
   for(int i=0;i<4;i++){Native950Abilities.tick(p);c.beforeMovement();Native950NecromancyAbilityExpansion.tick(p,c,rolls);f.drain();}
   System.out.println("DEATH_SPREAD retired="+respawn+" damage="+(hp-other.getHitpoints()));check(other.getHitpoints()<hp,"Normal same-life Bloat spreads after death even if the source registry was retired");
   check(f.transport.terminalFailure()==null,name+" native transport healthy");
  }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);if(other!=null)World.removeNative950Npc(other);}
 }}
 private static NPC npc(Native950MeleeCombat c,int x){NPC n=NPC.createNative950(12353,new WorldTile(x,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,1,30,3,63,-1,-1,-1,0,0,"Respawn target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);c.attachEncounter(n,profile,new Native950BossEncounter(){},null);return n;}
}
