package com.rs.game.player.client;
import com.rs.game.item.Item;import com.rs.game.player.Player;import java.util.*;
/** Current wiki chest formula. Unknown forsaken-amulet and luck modifiers are deliberately not invented. */
final class Native950BBarrowsRewards {
 static final int[][] GEAR={{4708,4712,4714,4710,25652,25672},{4716,4720,4722,4718},{4724,4728,4730,4726},{4732,4736,4738,4734,25918,25895},{4745,4749,4751,4747},{4753,4757,4759,4755},{21736,21752,21760,21744}};
 static List<Item> roll(Native950BBarrowsRun run){return roll(run.player,run.flags,run.potential,run.random);}
 static List<Item> roll(Player player,int flags,int potential,Native950BossRandom random){List<Item> items=new ArrayList<Item>();List<Integer> brothers=new ArrayList<Integer>();for(int n=0;n<7;n++)if((flags&(1<<n))!=0)brothers.add(n);int count=brothers.size();
  for(int roll=0;roll<Math.min(count+1,7);roll++){
   if(count>0&&random.chance(1D/Math.max(450-58*count,73))){int[] gear=GEAR[random.pick(brothers)];items.add(new Item(gear[random.between(0,gear.length-1)]));}
   else if(random.chance(1D/(20-count)))items.add(new Item(30004,random.between(1,5)));
   // Wiki's N=7 expression divides by zero; explicitly clamp its denominator to the N=6 rate.
   else if(defender(player)&&random.chance(1D/(50*Math.max(1,7-count))))items.add(new Item(36156));
   else{int r=random.between(0,Math.min(potential,1000)+2*count);if(r<380)items.add(new Item(995,random.between(2,774)));else if(r<505)items.add(new Item(558,random.between(253,336)));else if(r<630)items.add(new Item(562,random.between(112,139)));else if(r<755)items.add(new Item(560,random.between(70,83)));else if(r<880)items.add(new Item(565,random.between(37,43)));else if(r<1005)items.add(new Item(4740,random.between(35,40)));else if(r<1011)items.add(new Item(random.chance(.5)?985:987));else items.add(new Item(1149));}
  }
  if((flags&128)!=0&&random.chance(1D/96))items.add(new Item(new int[]{37433,37437,37441,37445,37449}[random.between(0,4)]));
  if(random.chance(1D/(120+8*(7-count)))){int clue=random.chance(.01)?42010:42009;if(owned(player,clue)<25)items.add(new Item(clue));}
  if(random.chance(1D/500))items.add(new Item(63092));return items;
 }
 private static boolean defender(Player p){if(p==null)return false;for(Item i:p.getInventory().items.getItems())if(eligible(i))return true;for(Item i:p.getEquipment().getItems().getItems())if(eligible(i))return true;return false;}
 private static boolean eligible(Item item){if(item==null)return false;int id=item.getId();return id==20072||id>=36153&&id<=36162&&id!=36156&&id!=36159||id>=37569&&id<=37574;}
 private static int owned(Player p,int id){if(p==null)return 0;long count=p.getInventory().items.getNumberOf(id);for(Item[] tab:p.getBank().bankTabs)for(Item i:tab)if(i!=null&&i.getId()==id)count+=i.getAmount();for(Item i:Native950BossRewardContainers.contents(p,Native950BBarrowsBrothers.KEY))if(i.getId()==id)count+=i.getAmount();return (int)Math.min(Integer.MAX_VALUE,count);}
}