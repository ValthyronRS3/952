package com.rs.game.player.client;
import com.rs.game.player.Player;

/** Port workshop completions, excluding tradeable armour, repairs and elite-kit upgrades. */
final class Native950AchievementPorts {
 static final int[][] ITEMS={
  {406,26352,26353,26354,38813,38807,30574,30575},
  {411,26334,26335,26336,38811,38805,33886,33889},
  {412,26322,26323,26324,38812,38806,33879,33882}
 };
 static void made(Player p,int product){for(int[] row:ITEMS)for(int i=1;i<row.length;i++)if(row[i]==product){Native950AchievementEvents.mark(p,row[0],i-1);return;}}
 private Native950AchievementPorts(){}
}
