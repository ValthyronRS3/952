package com.rs.game.player.client;
import com.rs.game.item.Item;import com.rs.game.player.Player;import java.io.*;import java.util.*;import java.util.function.IntUnaryOperator;
/** Known published easy rewards. Conditional row weights are exact; the source calls the unique
 * branch approximately1/16. Unpublished pity threshold, compass and furniture-plan rates are omitted. */
final class Native950ClueRewards {
 static final class Row{final char table;final int id,min,max,weight;Row(String[]p){table=p[0].charAt(0);id=Integer.parseInt(p[1]);min=Integer.parseInt(p[2]);max=Integer.parseInt(p[3]);weight=Integer.parseInt(p[4]);}}
 static final List<Row> ROWS=new ArrayList<>();static final Map<Integer,Integer> CAPS=new HashMap<>();
 static{try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950ClueRewards.class.getResourceAsStream("/native950/clue-easy-rewards-950.tsv"),"UTF-8"))){String l;while((l=r.readLine())!=null){if(l.startsWith("#")||l.trim().isEmpty())continue;Row row=new Row(l.split("\t"));if(row.id<1||row.min<1||row.max<row.min||row.max>5000||row.weight<1)throw new IOException("Invalid clue reward");ROWS.add(row);CAPS.put(row.id,Math.max(CAPS.getOrDefault(row.id,0),row.max));}CAPS.put(42010,1);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 static void verifyRows(){int u=0,c=0,s=0;for(Row r:ROWS){if(!Native950ClueAssets.PINS.containsKey("item."+r.id))throw new IllegalStateException("Unpinned reward "+r.id);if(r.table=='U')u+=r.weight;else if(r.table=='C')c+=r.weight;else if(r.table=='S')s+=r.weight;else throw new IllegalStateException("Unknown clue table");}if(u!=146||c!=870||s!=1920)throw new IllegalStateException("Clue reward weights changed");}
 static Row choose(char table,int roll){int total=table=='U'?146:table=='C'?870:1920;if(roll<0||roll>=total)throw new IllegalArgumentException("Clue roll bound");for(Row r:ROWS)if(r.table==table){if(roll<r.weight)return r;roll-=r.weight;}throw new IllegalStateException("Clue reward table hole");}
 static Item[] roll(Player p,IntUnaryOperator random){int n=Native950LeagueRelics.clueRewardRolls(p,2+random.applyAsInt(3));boolean unique=false;List<Item> result=new ArrayList<>();long biscuits=Native950Clues.countOwned(p,19467);
  for(int i=0;i<n;i++){char table;if(random.applyAsInt(16)==0){table='U';unique=true;}else table=i==n-1&&!unique?'S':'C';Row row=choose(table,random.applyAsInt(table=='U'?146:table=='C'?870:1920));int amount=row.min+(row.max>row.min?random.applyAsInt(row.max-row.min+1):0);
   if(row.id==19467){int keep=(int)Math.min(amount,Math.max(0,200-biscuits));if(keep>0)result.add(new Item(19467,keep));if(keep<amount)result.add(new Item(10476,amount-keep));biscuits+=keep;}else result.add(new Item(row.id,amount));
  }if(random.applyAsInt(50)==0)result.add(new Item(42010));return result.toArray(new Item[0]);
 }
 static boolean valid(Item i){Integer cap=i==null?null:CAPS.get(i.getId());return cap!=null&&i.getAmount()>0&&i.getAmount()<=cap;}
 static boolean easyUnique(int id){for(Row row:ROWS)if(row.table=='U'&&row.id==id)return true;return false;}
}