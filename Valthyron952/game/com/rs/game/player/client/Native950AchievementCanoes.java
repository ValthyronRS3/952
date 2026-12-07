package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** A canoe travel receipt is credited only after its scheduled movement actually arrives. */
final class Native950AchievementCanoes {
 private static final Object PENDING=new Object();
 static void shaped(Player p,int station,int type){if(station==3&&type==3)Native950AchievementEvents.mark(p,986,0);}
 static boolean boater(Player p){
  Item hat=p.getEquipment().getItem(Equipment.SLOT_HAT);if(hat==null)return false;
  int id=hat.getId();ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d.lendTemplateId!=-1&&d.lendId!=-1)id=d.lendId;
  return id>=7319&&id<=7327&&(id&1)==1||id==41946||id>=10758&&id<=10766&&(id&1)==0;
 }
 static void departed(Player p,int from,int to,int type){
  if(to==4&&type==3)p.getTemporaryAttributtes().put(PENDING,from==0&&boater(p));
 }
 static void arrived(Player p){
  Object receipt=p.getTemporaryAttributtes().remove(PENDING);if(!(receipt instanceof Boolean)||!p.matches(Native950Canoes.WILDERNESS))return;
  Native950AchievementEvents.mark(p,1013,0);if((Boolean)receipt)Native950AchievementEvents.mark(p,347,0);
 }
 private Native950AchievementCanoes(){}
}

