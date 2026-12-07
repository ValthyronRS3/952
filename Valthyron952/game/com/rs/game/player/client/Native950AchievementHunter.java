package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

final class Native950AchievementHunter {
 static void collected(Player p,Native950HunterCreatures.Row row,WorldTile trap){
  if(row==null||trap==null)return;
  if("Golden warbler".equals(row.name))Native950AchievementEvents.mark(p,511,0);
  if("Red salamander".equals(row.name)&&Native950AchievementCrafting.area(trap,2430,3190,2500,3270,0))Native950AchievementEvents.mark(p,499,0);
  if("Black salamander".equals(row.name)&&Native950AchievementCrafting.area(trap,3270,3630,3345,3710,0))Native950AchievementEvents.mark(p,1015,0);
 }
 private Native950AchievementHunter(){}
}
