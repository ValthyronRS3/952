package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** GWD unique roll, conditional hilt, common supplies, and room-wide journal companions. */
final class Native950Gwd1Loot {
 private Native950Gwd1Loot(){}
 static Native950BossLoot.Policy policy(final Native950Gwd1Room room){return Native950BossLoot.Policy.custom((b,n,kit)->allocate(room,b,n,kit));}
 static void allocate(Native950Gwd1Room room,Native950BossBattle b,NPC killed,Native950BossLoot.Kit kit){
  if(kit.ranking().isEmpty())return;Player winner=kit.ranking().keySet().iterator().next();
  List<Item> items=new ArrayList<Item>(kit.roll("main"));boolean unique=kit.random().chance(1D/64D),hilt=false;
  if(unique)items.addAll(kit.roll("unique"));else if(hilt=kit.random().chance(1D/512D))items.addAll(kit.roll("hilt"));else{
   List<Item> common=kit.roll("common");items.addAll(common);for(Item item:common){int id=item.getId();
    if(room.faction==1){if(id==3042||id==169)items.add(new Item(163,3));if(id==6687)items.add(new Item(3024,3));}
    if(room.faction==2&&id==169)items.add(new Item(163,3));
    if(room.faction==3){if(id==3026)items.add(new Item(189,3));if(id==145||id==7937)items.add(new Item(157,3));}
   }
  }
  if(kit.random().chance(1D/128D)){List<Item> available=new ArrayList<Item>();for(Item item:kit.always("warpriest"))if(!owns(winner,item.getId()))available.add(item);if(!available.isEmpty())items.add(available.get(kit.random().between(0,available.size()-1)));}
  kit.award(winner,items,Native950BossLoot.Destination.GROUND);
  // Journals go to everybody present, without enrolling those players in the winner's pet/charm roll.
  if(unique||hilt){if(Native950BGwdGeneralJournal.handles(room.faction)){Native950BGwdGeneralJournal.drop(room,b,killed,kit);}/* BOSSAUTH gwd1: Graardor/Zilyana/K'ril books are per-player scenery */else{List<Item> journal=kit.always("journal");for(Player p:b.roster().members())if(p!=null&&!p.isDead()&&!p.hasFinished()&&b.arena().contains(p)&&!kit.owns(p,journal.get(0).getId()))kit.dropAt(p,p,journal);}}
 }
 private static boolean owns(Player p,int id){for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id)return true;for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&item.getId()==id)return true;for(Item[] tab:p.getBank().bankTabs)for(Item item:tab)if(item!=null&&item.getId()==id)return true;return false;}
}
