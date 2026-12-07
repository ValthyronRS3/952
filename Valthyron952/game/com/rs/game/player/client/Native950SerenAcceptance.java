package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

public final class Native950SerenAcceptance {
 static int checks;
 static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{tables();run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950SerenAcceptance: "+checks+" rare-table, luck, ownership, timing and reward checks");System.exit(0);
 }
 static IntUnaryOperator sequence(int... values){int[] at={0};return bound->{int n=values[at[0]++%values.length];if(n<0||n>=bound)throw new AssertionError("Roll "+n+" / "+bound);return n;};}
 static void tables(){
  for(int tier=0;tier<=4;tier++){
   int total=128-8*Math.max(0,tier-1);Map<Integer,Integer> histogram=new HashMap<>();
   for(int n=0;n<total;n++){Item item=Native950SerenSpirit.reward(tier,sequence(n,0,0));histogram.merge(item.getId(),1,Integer::sum);check(item.getAmount()>0,"Positive rare reward");}
   check(histogram.get(1631)==16,"Dragonstone retains published weight at tier "+tier);
   check(histogram.containsKey(1776)==(tier<2),"Molten glass filter "+tier);check(histogram.containsKey(44808)==(tier<3),"Runite filter "+tier);check(histogram.containsKey(378)==(tier<4),"Lobster filter "+tier);
  }
  check(Native950SerenSpirit.reward(4,sequence(103,0,0)).getId()==39814,"Tier four successful HSR branch");
  check(Native950SerenSpirit.reward(4,sequence(103,0,9)).getId()==2064,"Tier four failed HSR branch gives real cocktail");
  check(Native950SerenSpirit.reward(0,sequence(127,0)).getId()==2259,"No tier-four luck gives batta");
  check(Native950SerenSpirit.reward(4,sequence(103,1279)).getId()==20667,"Tier four Vecna branch");
  check(Native950SerenSpirit.reward(0,sequence(127,1279,0)).getId()==995,"Without tier four Vecna branch gives coins");
  for(int n=0;n<1280;n++){Item item=Native950SerenSpirit.reward(4,sequence(103,n,0));check(item.getAmount()>0,"Every super-table slot returns a reward");}
 }
 static void run()throws Exception{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;Native950GraceAcceptance.wear(p,0);Native950SerenSpirit.random=bound->0;Native950Dnd.put(p,"seren.minute",0);Native950GraceAcceptance.Hold action=new Native950GraceAcceptance.Hold();p.getActionManager().setAction(action);
  Native950SerenSpirit.xp(p,Skills.WOODCUTTING,1);check(Native950SerenSpirit.SPAWNS.size()==1,"First eligible XP spawns spirit");NPC spirit=Native950SerenSpirit.SPAWNS.keySet().iterator().next();
  Native950SerenSpirit.xp(p,Skills.FISHING,100);check(Native950SerenSpirit.SPAWNS.size()==1,"Second gathering skill cannot reroll this minute");
  check(Native950SerenSpirit.handles(spirit,1),"Actual cache exposes Capture");
  Player another=Player.createNative950("other-seren-owner",new WorldTile(p),f.channel);check(!Native950SerenSpirit.visible(another,spirit)&&Native950SerenSpirit.visible(p,spirit),"Only owner sees spirit");
  Player relog=Player.createNative950(p.getUsername(),new WorldTile(p),f.channel);check(Native950SerenSpirit.visible(relog,spirit),"Relog preserves character ownership");
  check(Native950SerenSpirit.collect(p,spirit,1)&&!Native950SerenSpirit.SPAWNS.containsKey(spirit)&&p.getBank().containsItem(1631,1),"Capture delivers rare-table gift to bank");check(p.getActionManager().getAction()==action,"Capture preserves gathering action");
  check(!Native950SerenSpirit.collect(p,spirit,1),"Duplicate capture cannot reward twice");
  Native950Dnd.put(p,"seren.minute",0);Native950SerenSpirit.xp(p,Skills.CRAFTING,100);check(Native950SerenSpirit.SPAWNS.isEmpty(),"Artisan XP cannot spawn spirit");
  for(int[] ring:new int[][]{{39818,1},{2572,2},{39808,3},{39812,4},{44560,4}}){p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(ring[0]));check(Native950SerenSpirit.luckTier(p)==ring[1],"Equipped luck ring tier "+ring[1]);}
  p.getEquipment().getItems().set(Equipment.SLOT_RING,null);f.give(39812,1);check(Native950SerenSpirit.luckTier(p)==0,"Backpack luck ring gives no effect");
  spirit=Native950SerenSpirit.spawn(p);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(39812));Native950SerenSpirit.random=sequence(103,0,0);Native950SerenSpirit.collect(p,spirit,1);check(p.getBank().containsItem(39814,1),"Luck equipped after spawn applies at capture");
  NPC expires=Native950SerenSpirit.spawn(p);Native950SerenSpirit.expire(expires);check(!Native950SerenSpirit.SPAWNS.containsKey(expires),"Expired spirit retires without reward");
  p.getBank().bankTabs=new Item[][]{new Item[]{new Item(1513,Integer.MAX_VALUE)}};check(Native950SerenSpirit.deliver(p,new Item(1514,65)).contains("backpack")&&f.amount(1514)==65,"Full bank stack gives noted backpack reward");
  f.clear();p.getBank().bankTabs=new Item[][]{new Item[0]};check(Native950SerenSpirit.deliver(p,new Item(1514,65)).contains("bank")&&p.getBank().containsItem(1513,65),"Noted reward normalizes only in bank");
  f.drain();check(f.transport.terminalFailure()==null,"Transport healthy");
 }finally{for(NPC npc:new ArrayList<>(Native950SerenSpirit.SPAWNS.keySet()))Native950SerenSpirit.despawn(npc);Native950SerenSpirit.random=com.rs.utils.Utils::random;}}
}
