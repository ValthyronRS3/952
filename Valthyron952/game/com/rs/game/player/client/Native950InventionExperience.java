package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Current Equipment level rules: item XP belongs to each direct, committed hit.
 * Uses unscaled monster combat XP, excluding Constitution. No account XP multiplier,
 * kill-time second award, inventory tool, or familiar/reflected damage enters this path. */
public final class Native950InventionExperience {
 private static Object verified;
 private Native950InventionExperience(){}
 static void combat(Player player,NPC target,int maximumHp,int actualDamage,Hit.HitLook look){
  if(player==null||!player.isNative950()||!player.isActive()||player.hasFinished()||player.isDead()
   ||player.getRealChannel()==null||!player.getRealChannel().isActive()||target==null||actualDamage<=0||maximumHp<=0
   ||!direct(look))return;
  Native950InventionCombatPerks.dealt(player,actualDamage);
  double published=Native950MeleeTrainingNpcs.publishedExperience(target.getId());
  for(int slot:new int[]{3,4,5,7}){
   Item item=player.getEquipment().getItem(slot);
   if(!Native950ChargePack.powered(player,item))continue;
   verify();
   int kind=Native950InventionItems.kind(item.getId());
   if(kind!=1&&kind!=2&&kind!=4&&kind!=5)continue;
   Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(item.getId());
   if(type==null||type.slot!=slot)continue;
   int rank=Native950ChargePack.rank(item,14);
   if(rank>4)continue;
   double gain=combatXp(maximumHp,actualDamage,published,type.twoHanded,rank);
   gain=Native950InventionCapacitor.adjust(player,item.getInventionData().getXp(),gain); // BIG8P2 invention: XP Capacitor 5000
   int before=Native950ChargePack.itemLevel(player,item);
   item.getInventionData().setXp(accumulate(item.getInventionData().getXp(),gain));
   int after=Native950ChargePack.itemLevel(player,item);
   if(after>before)player.sendMessage(type.name+" has reached item level "+after+".");
   Native950InternalArmour.refresh(player);
   if(after>before)Native950InventionMechanisedSiphon.levelled(player,item,slot,after); // BIG8P2 invention: mechanised siphon
  }
 }
 static void skilling(Player player,Item item,int skill,double baseXp){
  if(player==null||!player.isNative950()||!player.isActive()||player.hasFinished()||player.isDead()
   ||player.getRealChannel()==null||!player.getRealChannel().isActive()||player.getEquipment().getItem(3)!=item
   ||!Native950ChargePack.powered(player,item))return;
  verify();int rank=Native950ChargePack.rank(item,14);if(rank>4)return;
  double gain=skillXp(skill,baseXp,rank);if(gain<=0)return;
  gain=Native950InventionCapacitor.adjust(player,item.getInventionData().getXp(),gain); // BIG8P2 invention: XP Capacitor 5000
  int before=Native950ChargePack.itemLevel(player,item);item.getInventionData().setXp(accumulate(item.getInventionData().getXp(),gain));
  int after=Native950ChargePack.itemLevel(player,item);
  if(after>before)player.sendMessage(Native950CacheItems.definition(item.getId()).name+" has reached item level "+after+".");
  if(after>before)Native950InventionMechanisedSiphon.levelled(player,item,3,after); // BIG8P2 invention: mechanised siphon
 }
 static double skillXp(int skill,double baseXp,int enlightened){
  if(!Double.isFinite(baseXp)||baseXp<0||enlightened<0||enlightened>4)throw new IllegalArgumentException("Invalid gathering item XP");
  // BIG8P2 invention: Runecrafting 6.5% (wiki Crystal binding rod: "item experience at a rate of 6.5% of the base experience of crafting runes").
  // Wiki Equipment level#Skilling: 28.8% Archaeology; 11.8% Fishing/Mining/Woodcutting; 6.5% Firemaking; 7.8% Smithing; 3.2% Thieving.
  int per1000=skill==com.rs.game.player.Skills.ARCHAEOLOGY?288:skill==com.rs.game.player.Skills.MINING||skill==com.rs.game.player.Skills.WOODCUTTING||skill==com.rs.game.player.Skills.FISHING?118
   :skill==com.rs.game.player.Skills.FIREMAKING||skill==com.rs.game.player.Skills.RUNECRAFTING?65:skill==com.rs.game.player.Skills.SMITHING?78:skill==com.rs.game.player.Skills.THIEVING?32:0;
  if(per1000==0)return 0;
  return Math.floor(per1000*baseXp)/1000*(1+.03*enlightened);
 }
 static boolean direct(Hit.HitLook look){return look==Hit.HitLook.MELEE_DAMAGE||look==Hit.HitLook.RANGE_DAMAGE||look==Hit.HitLook.MAGIC_DAMAGE;}
 static double combatXp(int maximumHp,int actualDamage,double published,boolean twoHanded,int enlightened){
  if(!Double.isFinite(published)||published<0||enlightened<0||enlightened>4)throw new IllegalArgumentException("Invalid equipment XP inputs");
  if(maximumHp<=0||actualDamage<=0)return 0;
  double pool=published>0?Math.min(1,actualDamage/(double)maximumHp)*published:Native950MeleeFormulas.killExperience(maximumHp,actualDamage);
  return pool*(twoHanded?.09:.045)*(1+.03*enlightened);
 }
 static double accumulate(double current,double gain){
  if(!Double.isFinite(current)||!Double.isFinite(gain)||current<0||gain<0||current>1000000)throw new IllegalArgumentException("Invalid equipment XP");
  return Math.min(1000000,current+gain);
 }
 private static synchronized void verify(){
  if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Equipment XP requires the paired cache");
  if(verified==Cache.STORE)return;
  if(!"Enlightened".equals(InventionDefinitions.getPerkNameById(14)))throw new IllegalStateException("Enlightened cache contract changed");
  verified=Cache.STORE;
 }
}
