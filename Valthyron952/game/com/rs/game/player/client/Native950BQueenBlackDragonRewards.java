package com.rs.game.player.client;
import com.rs.game.item.Item;import com.rs.game.player.Player;import java.util.*;import java.io.*;
/** QBD coffer: current Wiki boss37182339 and rare table37126411, base luck. */
final class Native950BQueenBlackDragonRewards {
 static final String KEY="queen-black-dragon";
 static final class Row{final String group;final int item,low,high,weight;Row(Map<String,String> r){group=r.get("group");item=Integer.parseInt(r.get("itemId"));low=Integer.parseInt(r.get("low"));high=Integer.parseInt(r.get("high"));weight=Integer.parseInt(r.get("weight"));if(item<0||low<1||high<low||weight<1)throw new IllegalStateException("Invalid QBD coffer row");}}
 private static final Map<String,List<Row>> GROUPS=new LinkedHashMap<String,List<Row>>();
 static {for(Map<String,String> r:Native950BossDataTable.load(KEY,"coffer.tsv")){Row row=new Row(r);List<Row> group=GROUPS.get(row.group);if(group==null){group=new ArrayList<Row>();GROUPS.put(row.group,group);}group.add(row);}requireTotal("main",109);requireTotal("healing",3);requireTotal("rare",128);requireTotal("super",1280);requireTotal("unique",23);}
 private Native950BQueenBlackDragonRewards(){}
 static Native950BossLoot.Policy policy(){return Native950BossLoot.Policy.custom((battle,npc,kit)->{if(kit.ranking().isEmpty())return;verify();Player winner=kit.ranking().keySet().iterator().next();kit.award(winner,roll(winner,kit),Native950BossLoot.Destination.CONTAINER);});}
 static void verify(){String path=Native950BossDataTable.path(KEY,"pins.properties");Native950QuestPinFile.verify(path);Properties pins=new Properties();try(InputStream in=Native950BQueenBlackDragonRewards.class.getResourceAsStream(path)){pins.load(in);}catch(IOException e){throw new IllegalStateException(e);}for(List<Row> group:GROUPS.values())for(Row row:group)if(row.item>0&&!pins.containsKey(Native950QuestPinFile.itemKey(row.item)))throw new IllegalStateException("Unpinned QBD reward "+row.item);for(int id:new int[]{44809,24368,24369,24370,24371,63093})if(!pins.containsKey(Native950QuestPinFile.itemKey(id)))throw new IllegalStateException("Unpinned QBD extra "+id);}
 static List<Item> roll(Player p,Native950BossLoot.Kit kit){Native950BossRandom rng=kit.random();List<Item> result=new ArrayList<Item>();for(Row row:GROUPS.get("always"))add(result,row,rng);add(result,pick("healing",rng.between(0,2)),rng);Row main=pick("main",rng.between(0,108));if(main.item==0){rare(result,rng);add(result,pick("super",rng.between(0,1279)),rng);}else{add(result,main,rng);if(main.item==44810)result.add(new Item(44809,25));}
  // One journal at a time; native ownership includes backpack, bank, custody and collected log.
  for(int journal=24368;journal<=24371;journal++)if(!kit.owns(p,journal)){if(journal==24368||rng.chance(1D/9D))result.add(new Item(journal));break;}
  int unique=rng.between(0,252);if(unique<23)add(result,pick("unique",unique),rng);
  if(rng.chance(1D/500D))result.add(new Item(63093));
  return result;
 }
 private static void rare(List<Item> out,Native950BossRandom rng){Row row=pick("rare",rng.between(0,127));if(row.item==0)row=pick("super",rng.between(0,1279));add(out,row,rng);}
 private static void add(List<Item> out,Row row,Native950BossRandom rng){if(row.item<=0)throw new IllegalStateException("Unexpanded QBD subtable");out.add(new Item(row.item,rng.between(row.low,row.high)));}
 static Row pick(String group,int roll){for(Row row:GROUPS.get(group)){if(roll<row.weight)return row;roll-=row.weight;}throw new IllegalArgumentException("QBD roll outside table "+group);}
 private static void requireTotal(String group,int expected){int sum=0;List<Row> rows=GROUPS.get(group);if(rows==null)throw new IllegalStateException("Missing QBD table "+group);for(Row row:rows)sum+=row.weight;if(sum!=expected)throw new IllegalStateException("Wrong QBD table total "+group);}
}
