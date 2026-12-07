package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** Receipts after accepted food, equipment and Lunar spell transactions. */
final class Native950AchievementEveryday {
 static final int[] POTATOES={6701,6703,7054,6705,7056,7058,7060};
 static void eaten(Player p,int item){for(int n=0;n<POTATOES.length;n++)if(item==POTATOES[n])Native950AchievementEvents.mark(p,341,n);}
 // The surface Kharidian desert south of Shantay Pass. Underground rooms and Al Kharid do not qualify.
 static boolean desert(Player p){return Native950AchievementCrafting.area(p,3136,2688,3519,3135,0);}
 static boolean worn(Player p,int slot,int id){Item i=p.getEquipment().getItems().get(slot);return i!=null&&i.getId()==id;}
 static void equipped(Player p,int id){
  Native950LeaguesLumbridge.equipped(p,id);
  Native950LeaguesKaramja.equipped(p,id);
  Native950LeaguesDesert.equipped(p,id);
  Native950LeaguesGlobal.equipped(p);
  if(Native950SlayerHelmet.tier(id)==5&&worn(p,Equipment.SLOT_HAT,id)&&Native950AbilityUnlocks.has(p,Native950SlayerHelmet.LENS_UNLOCK))Native950AchievementEvents.mark(p,3611,0);
  if((id==1833||id==1835||id==1837)&&desert(p)&&worn(p,Equipment.SLOT_CHEST,1833)&&worn(p,Equipment.SLOT_LEGS,1835)&&worn(p,Equipment.SLOT_FEET,1837))Native950AchievementEvents.mark(p,509,0);
 }
 static void humidifiedWaterskin(Player p){if(desert(p))Native950AchievementEvents.mark(p,531,0);}
 private Native950AchievementEveryday(){}
}
