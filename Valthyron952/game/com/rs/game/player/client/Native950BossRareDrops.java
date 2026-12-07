package com.rs.game.player.client;
import com.rs.game.item.Item;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Current Wiki base-luck rare and super-rare tables; no invented luck/Vecna branch. */
final class Native950BossRareDrops {
 static final String ROOT="/native950/bosses/common-rares/";
 static final class Row {final int id,low,high,weight;Row(String[] s){id=Integer.parseInt(s[1]);low=Integer.parseInt(s[2]);high=Integer.parseInt(s[3]);weight=Integer.parseInt(s[4]);if(id<0||low<1||high<low||weight<1)throw new IllegalStateException("Bad rare table row");}}
 static final Map<String,List<Row>> TABLES=load();
 private static Map<String,List<Row>> load(){Map<String,List<Row>> out=new HashMap<>();try(BufferedReader r=new BufferedReader(new InputStreamReader(Native950BossRareDrops.class.getResourceAsStream(ROOT+"tables.tsv"),StandardCharsets.UTF_8))){String s;r.readLine();while((s=r.readLine())!=null){if(s.isEmpty())continue;String[] a=s.split("\t",-1);out.computeIfAbsent(a[0],k->new ArrayList<>()).add(new Row(a));}}catch(IOException e){throw new IllegalStateException(e);}if(total(out.get("rare"))!=128||total(out.get("super"))!=1280)throw new IllegalStateException("Rare table weight drift");return out;}
 private static int total(List<Row> rows){return rows==null?0:rows.stream().mapToInt(r->r.weight).sum();}
 static void verify(){Native950QuestPinFile.verify(ROOT+"pins.properties");Properties p=new Properties();try(InputStream in=Native950BossRareDrops.class.getResourceAsStream(ROOT+"pins.properties")){p.load(in);}catch(IOException e){throw new IllegalStateException(e);}for(List<Row> rows:TABLES.values())for(Row row:rows)if(row.id>0&&!p.containsKey(Native950QuestPinFile.itemKey(row.id)))throw new IllegalStateException("Unpinned rare item "+row.id);}
 static boolean contains(int id){for(List<Row> rows:TABLES.values())for(Row r:rows)if(r.id==id)return true;return false;}
 static List<Item> roll(Native950BossRandom rng){verify();return Collections.singletonList(choose(rng));}
 static Item choose(Native950BossRandom rng){Row r=pick(TABLES.get("rare"),rng.between(0,127));if(r.id==0)r=pick(TABLES.get("super"),rng.between(0,1279));return new Item(r.id,rng.between(r.low,r.high));}
 private static Row pick(List<Row> rows,int n){for(Row r:rows){if(n<r.weight)return r;n-=r.weight;}throw new IllegalStateException("Rare table selection");}
 private Native950BossRareDrops(){}
}
