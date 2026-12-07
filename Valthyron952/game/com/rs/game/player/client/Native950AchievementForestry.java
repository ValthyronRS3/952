package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

final class Native950AchievementForestry {
 static void chopped(Player p,WorldObject tree,int log,int quantity){
  if(tree==null||quantity<=0)return;
  Native950AchievementRegionalChains.chopped(p,tree,log);
  if(log==1511&&Native950AchievementCrafting.area(tree,3140,3140,3263,3198,0))Native950AchievementEvents.mark(p,814,0);
  if(log==1519&&Native950AchievementCrafting.at(tree,38616,3235,3232,0))Native950AchievementEvents.mark(p,828,0);
 }
 static void burned(Player p,int log,WorldTile tile){
  if(log==1515&&(Native950AchievementCrafting.area(tile,3226,3211,3231,3216,2)||Native950AchievementCrafting.area(tile,3226,3222,3231,3227,2)))Native950AchievementEvents.mark(p,843,0);
  if(log==1513&&Native950AchievementCrafting.area(tile,2690,3450,2748,3500,0))Native950AchievementEvents.mark(p,924,0);
 }
 private Native950AchievementForestry(){}
}
