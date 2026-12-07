package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/** Validated altar use and committed bone offerings; exact paired-cache scene anchors. */
final class Native950AchievementAltars {
 static boolean at(WorldObject o,int id,int x,int y,int z){return o!=null&&o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==z;}
 static void prayed(Player p,WorldObject o,boolean restored){
  if(at(o,34616,2528,3287,0))Native950AchievementEvents.mark(p,450,0);
  if(restored&&at(o,39842,2995,3177,0))Native950AchievementEvents.mark(p,664,0);
  if(at(o,409,2694,3462,0))Native950AchievementEvents.mark(p,905,0);
  if(p.getPrayer().getPrayerpoints()<=0)return;
  if(at(o,118321,3245,3206,0)&&p.getPrayer().usingPrayer(0,6)
       &&Native950PrayerTiers.tier(6,p.getSkills().getLevel(com.rs.game.player.Skills.PRAYER))==2)
   Native950AchievementEvents.mark(p,841,0);
  if(at(o,47120,3181,5705,0)&&p.getPrayer().usingPrayer(1,30))Native950AchievementEvents.mark(p,994,0);
 }
 static void offered(Player p,WorldObject o,int item){
  Native950PrayerRemains.Row row=Native950PrayerRemains.verified(item);
  if(row==null||row.ash)return;
  Native950LeaguesGlobal.offered(p,item);
  if(at(o,122374,3239,3608,0)||at(o,122374,2947,3820,0)){
   Native950AchievementEvents.mark(p,998,0);
   if(item==536)Native950LeaguesGlobal.chaosAltar(p);
  }
 }
 private Native950AchievementAltars(){}
}
