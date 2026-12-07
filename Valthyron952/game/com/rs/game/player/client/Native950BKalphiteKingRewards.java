package com.rs.game.player.client;
import com.rs.game.item.Item;import com.rs.game.player.Player;import java.util.*;
/** A single 1/42 unique roll replaces the main table; all three forms share records. */
final class Native950BKalphiteKingRewards {
 static final int[] DRYGORES={26579,26583,26587,26591,26595,26599};
 static final java.util.Map<String,java.util.List<int[]>> RARE=new java.util.LinkedHashMap<>();
 static {for(java.util.Map<String,String> row:Native950BossDataTable.load("kalphite-king","rare.tsv"))RARE.computeIfAbsent(row.get("group"),k->new java.util.ArrayList<>()).add(new int[]{Integer.parseInt(row.get("itemId")),Integer.parseInt(row.get("low")),Integer.parseInt(row.get("high")),Integer.parseInt(row.get("weight"))});}
 static int[] pick(String group,Native950BossRandom random){int roll=random.between(0,"rare".equals(group)?127:1279);for(int[] row:RARE.get(group)){if(roll<row[3])return row;roll-=row[3];}throw new IllegalStateException("Bad rare table total");}
 static void rare(java.util.List<Item> items,Native950BossRandom random){int[] row=pick("rare",random);if(row[0]==0)row=pick("super",random);items.add(new Item(row[0],random.between(row[1],row[2])));}
 static boolean defender(Player p){for(com.rs.game.item.Item item:p.getInventory().getItems().getItems())if(item!=null&&defenderId(item.getId()))return true;for(com.rs.game.item.Item item:p.getEquipment().getItems().getItems())if(item!=null&&defenderId(item.getId()))return true;return false;}
 static boolean defenderId(int id){return id==36157||id==36158||id>=36160&&id<=36162||id>=36171&&id<=36175||id==36179||id==36180||id>=36181&&id<=36183;}
 static Native950BossLoot.Policy policy(){return Native950BossLoot.Policy.custom((battle,npc,kit)->{
  if(kit.ranking().isEmpty())return;Player owner=kit.ranking().keySet().iterator().next();List<Item> items=new ArrayList<Item>();items.add(new Item(26577));
  if(kit.random().chance(1D/42D))items.add(new Item(DRYGORES[kit.random().between(0,5)]));else items.addAll(kit.roll("main"));
  if(kit.random().chance(1D/500D))items.add(new Item(63069));
  if(defender(owner)&&kit.random().chance(1D/50D))items.add(new Item(36163));
  if(kit.random().chance(1D/50D))for(int i=0;i<3;i++)rare(items,kit.random());
  // BOSSAUTH fronts: the wiki tertiaries the policy missed (Kalphite King 37156424, Tertiary): Sealed clue scroll (hard) 10/1280;
  // "a 1/128 chance to roll for an elite clue scroll. If successful, there's a 1% chance it'll be upgraded to a sealed clue scroll
  // (master)"; Starved ancient effigy (DropsLineEffigy level 2500 -> the template's level cap 1000 -> 1/180, reduced per owned effigy)
  if(kit.random().chance(10D/1280D))items.add(new Item(42008));
  if(kit.random().chance(1D/128D))items.add(new Item(kit.random().chance(.01)?42010:42009));
  if(kit.random().chance(Native950BKerapacMechanics.effigyChance(Native950BKerapacRewards.effigies(owner),180)))items.add(new Item(18778));
  kit.award(owner,items,Native950BossLoot.Destination.GROUND);
 });}
 static void marauder(Native950BossFight f,Player p){if(p==null)return;Native950BossLoot.dropExtra(f.battle(),p,f.npc(),26577,1);int roll=f.random().between(0,49);if(roll<15)Native950BossLoot.dropExtra(f.battle(),p,f.npc(),roll<5?139:roll<10?3024:385,roll<10?1:2);
  int charm=f.random().between(0,999999),sum=0;int[] weights={93666,93697,226663,254959},ids={12158,12159,12160,12163};for(int i=0;i<4;i++){sum+=weights[i];if(charm<sum){Native950BossLoot.dropExtra(f.battle(),p,f.npc(),ids[i],1);break;}}
  int gem=f.random().between(0,1999);if(gem<10)Native950BossLoot.dropExtra(f.battle(),p,f.npc(),gem<5?30447:gem<8?30448:30449,1);
  if(f.random().chance(1D/9893D))Native950BossLoot.dropExtra(f.battle(),p,f.npc(),36814,1);
 }
}
