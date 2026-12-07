package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.item.floor.FloorItem;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import com.rs.game.player.content.dungeoneering.journals.Chronicles;import java.util.*;
/** Pickup, recorded pages, item Read and tutor replay all use native owner-thread custody. */
final class Native950DgJournals {
 static Native950Containers.Result take(Player p,Native950Containers c,FloorItem item){Native950Containers.Result key=Native950DgFloor.takeKey(p,c,item);if(key!=null)return key;if(!Native950DgRewardData.JOURNALS.contains(item.getId()))return null;if(!Native950DgBossLoot.owns(p,item))return Native950Containers.Result.STALE;
  try{Native950DgRewardState s=Native950DgRewardState.read(p);if(s.known(item.getId()))return Native950Containers.Result.STALE;s.learn(item.getId());Native950FeatureState next=s.prepare(p);Native950Containers.Result r=c.receiveGroundItem(item);if(r.moved>0){next.commit(p);p.sendMessage("This journal has been recorded. The Dungeoneering tutor can show it again.");}return r;}catch(IllegalArgumentException|IllegalStateException bad){p.sendMessage("Your journal could not be recorded; the page remains on the floor.");return Native950Containers.Result.STALE;}}
 static int[] itemIds(){return Native950DgRewardData.JOURNALS.stream().mapToInt(i->i).toArray();}
 static boolean handlesItem(Player p,int id,String option){return Native950DgRewardData.JOURNALS.contains(id)&&"Read".equalsIgnoreCase(option);}
 static void useInventory(Player p,int slot,int id,String option){if(handlesItem(p,id,option)&&slot>=0&&slot<28&&p.getInventory().getItem(slot)!=null&&p.getInventory().getItem(slot).getId()==id)read(p,id,0);}
 static void open(Player p){Native950DgJournalsUi.open(p);}
 static void open(Player p,int page){Native950DgJournalsUi.open(p);}
 static void read(Player p,int id,int page){Native950DgJournalsUi.read(p,id,page);}
}
