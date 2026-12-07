import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;
/**
 * SKILLS11P2 Smithing asset dump: the masterwork anvil project rows (RS3 wiki "Masterwork equipment", "Smithing#Masterwork
 * armour", "Masterwork 2h sword", "Armour spikes (alloy)") and the pins for every other masterwork item the native layer names
 * (alloy bars, folding, lined/unfinished/riveted pieces, final pieces, scroll of efficiency, luminite injector, Orthen core).
 *
 * Every row below is hand-written from the wiki recipe (inputs by name, verified in dumps/items.txt) and then checked against
 * the cache's production params: level 2645, XP 2697/10, progress 7801, quantity 2653, name, hammer 2650. The cache writes
 * metal-bank materials as 47066 "Metal bank object" x N (no identity), so the check is: every named direct input (2655../2665..)
 * and every struct input (2675.. -> identity 7763, repeated in 2655 or 2656, x 2666) must appear in the wiki row with the same amount, and the 47066 amounts must
 * add up to exactly what the wiki row has left over. A mismatch aborts the dump.
 * Usage: Native950SmithingSkills11P2AssetDump <cache> <out rows json> <out pins properties>
 */
public final class Native950SmithingSkills11P2AssetDump {
 static String sha(int index,int shift,int id)throws Exception{byte[] b=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(b==null)return null;StringBuilder h=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",x&255));return h.toString();}
 /** {product, heat material (bar field), tier, gate(0 none,1 aetherium,2 aetherium+WGS,3 still-aetherium), single(0/1), input id, amount, ...}. */
 static final int[][] ROWS={
  // Masterwork melee armour chain (wiki: Masterwork melee plate / Curved / Untempered / Masterwork melee armour piece).
  {45993,45991,99,0,0, 45991,1},
  {45995,45991,99,0,0, 45993,1},
  {45997,45991,99,0,0, 45995,1},
  {45999,45991,99,0,0, 45997,1},
  // Masterwork rivets: 1 steel bar -> 10 rivets, 300 progress, 75 XP (wiki Masterwork rivets).
  {46003,2353,20,0,0, 2353,1},
  // Masterwork melee armour trim: elder rune bar + malevolent essence + praesulic essence (melee), 100 XP (wiki).
  {46036,44844,90,2,0, 44844,1,46032,1,46034,1},
  // Trimmed masterwork melee armour (wiki "Trimmed masterwork melee armour#Creation": 2/5/3/1/1 trims).
  {46038,45991,99,2,0, 45955,1,46036,2},
  {46043,45991,99,2,0, 45960,1,46036,1},
  {46048,45991,99,2,0, 45965,1,46036,1},
  {46053,45991,99,2,0, 45970,1,46036,5},
  {46058,45991,99,2,0, 45975,1,46036,3},
  // Armour spikes (alloy): 1,000 armour spikes + 1 concentrated alloy bar, 99, 100 XP (wiki Armour spikes (alloy)).
  {47872,45984,99,0,0, 47071,1000,45984,1},
  // Masterwork 2h sword parts (wiki pages of each part; "You may only work on one masterwork piece at a time").
  {57446,57444,110,0,1, 2357,2,57444,1},
  {57447,57444,110,0,1, 2357,2,57444,1},
  {57448,57444,110,0,1, 2357,2,57444,1,57461,1},
  {57449,57444,110,0,1, 2357,2,57444,1},
  {57452,57444,110,0,1, 57435,1,57440,4,57442,4},
  {57453,57444,110,0,1, 57444,5},
  {57450,57444,110,0,1, 57448,1,57449,2},
  {57451,57444,110,0,1, 57446,1,57450,1,57458,1},
  {57454,57444,110,0,1, 57453,1},
  {57455,57444,110,0,1, 57454,1,57452,1},
  // Masterwork 2h sword: hilt + sharpened blade, 200 XP, It Still Should Have Been Called Aetherium (wiki).
  {57462,57444,110,3,1, 57451,1,57457,1},
 };
 /** Items the native masterwork layer names outside the project rows (all pinned). */
 static final int[] EXTRA={45984,45986,45988,45990,45991,46001,46007,46009,46010,46012,46014,46015,46017,46019,46020,46022,46024,46025,46027,46029,46030,
  45955,45960,45965,45970,45975,1741,2349,2351,2353,2359,2361,2363,44838,44840,44842,44844,57435,57444,47071,19670,44837,50806,47871,
  45680,45711,45742,45804,45835,57228,57259,57290,57352,57383};
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));TreeSet<Integer> items=new TreeSet<>(),structs=new TreeSet<>();
  StringBuilder json=new StringBuilder("{\n  \"rows\": [\n");int n=0;
  for(int[] r:ROWS){int id=r[0];ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d==null||!d.loaded||d.getCSOpcode(2640,0)!=14)throw new IllegalStateException("Not a smithing product "+id);
   int level=d.getCSOpcode(2645,0),progress=d.getCSOpcode(7801,0),qty=d.getCSOpcode(2653,1),tool=d.getCSOpcode(2650,0);double xp=d.getCSOpcode(2697,-1)/10.0;
   if(level!=r[2]&&!(r[1]==44844||r[1]==2353))throw new IllegalStateException("Level "+id+" "+level);
   if(progress<1)throw new IllegalStateException("No progress "+id);
   Map<Integer,Integer> wiki=new LinkedHashMap<>();for(int i=5;i<r.length;i+=2)wiki.merge(r[i],r[i+1],Integer::sum);
   Map<Integer,Integer> named=new TreeMap<>();int bank=0;
   for(int i=0;i<10;i++){int in=d.getCSOpcode(2655+i,0),c=d.getCSOpcode(2665+i,0);if(in==47066)bank+=c;else if(in>0)named.merge(in,c,Integer::sum);}
   for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s<=0)continue;structs.add(s);RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);int ident=m.getIntValue(7763);if(ident<1||m.getIntValue(2655)!=ident&&m.getIntValue(2656)!=ident)throw new IllegalStateException("Struct identity "+s);named.merge(ident,m.getIntValue(2666),Integer::sum);}
   Map<Integer,Integer> left=new LinkedHashMap<>(wiki);
   for(Map.Entry<Integer,Integer> e:named.entrySet()){Integer w=left.remove(e.getKey());if(w==null||w.intValue()!=e.getValue())throw new IllegalStateException("Input mismatch "+id+" "+e+" wiki "+wiki);}
   int rest=0;for(int v:left.values())rest+=v;if(rest!=bank)throw new IllegalStateException("Metal-bank mismatch "+id+" cache "+bank+" wiki "+left);
   if(n++>0)json.append(",\n");
   json.append("    {\"id\": ").append(id).append(", \"name\": \"").append(d.name.replace("\"","\\\"")).append("\", \"bar\": ").append(r[1]).append(", \"tier\": ").append(r[2]).append(", \"level\": ").append(level)
     .append(", \"xp\": ").append(xp).append(", \"progress\": ").append(progress).append(", \"upgrade\": 0, \"quantity\": ").append(qty).append(", \"station\": 187, \"tool\": ").append(tool)
     .append(", \"burial\": false, \"set\": false, \"metalBank\": ").append(bank>0).append(", \"masterwork\": true, \"gate\": ").append(r[3]).append(", \"single\": ").append(r[4]==1).append(", \"inputs\": [");
   int k=0;for(Map.Entry<Integer,Integer> e:wiki.entrySet()){if(k++>0)json.append(", ");json.append("{\"id\": ").append(e.getKey()).append(", \"amount\": ").append(e.getValue()).append("}");items.add(e.getKey());}
   json.append("]}");items.add(id);items.add(r[1]);if(tool>0)items.add(tool);
   System.out.println("row "+id+" "+d.name+" lvl="+level+" xp="+xp+" progress="+progress+" qty="+qty+" bank="+bank+" inputs="+wiki);
  }
  json.append("\n  ]\n}\n");Files.write(Paths.get(a[1]),json.toString().getBytes(StandardCharsets.UTF_8));
  for(int id:EXTRA)items.add(id);
  StringBuilder pins=new StringBuilder("# SKILLS11P2 Smithing pins: masterwork rows, alloy bars, folding, riveting, final pieces and the pass-2 beneficial items. Generated by tools/Native950SmithingSkills11P2AssetDump.java from the 2721 cache.\n");
  for(int id:items){String h=sha(19,8,id);if(h==null)throw new IllegalStateException("Missing item "+id);pins.append("item.").append(id).append('=').append(h).append('\n');}
  for(int s:structs){String h=sha(22,5,s);if(h==null)throw new IllegalStateException("Missing struct "+s);pins.append("struct.").append(s).append('=').append(h).append('\n');}
  Files.write(Paths.get(a[2]),pins.toString().getBytes(StandardCharsets.UTF_8));
  System.out.println("rows="+n+" items="+items.size()+" structs="+structs.size());
 }
}
