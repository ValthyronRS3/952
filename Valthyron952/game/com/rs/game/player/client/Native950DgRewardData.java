package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;import java.util.*;
/** Current boss item lists, paired-cache identities and explicitly retained tier weighting. */
final class Native950DgRewardData {
 static final String KEY="dungeoneering-floor-bosses";
 static final Map<Integer,Binding> BINDINGS=new LinkedHashMap<>(),BOUND=new LinkedHashMap<>();
 static final Map<String,List<Drop>> DROPS=new LinkedHashMap<>();
 static final Map<String,Integer> NOTES=new LinkedHashMap<>();
 static final List<Integer> JOURNALS=new ArrayList<>();static final int[] CHRONICLES=new int[30];
 static final Set<Integer> DUNGEON=new HashSet<>();
 static final class Binding {final int item,bound,tier;final boolean ammo;final String name;Binding(Map<String,String> m){item=i(m,"item");bound=i(m,"bound");tier=i(m,"tier");ammo="ammo".equals(m.get("kind"));name=m.get("name");}}
 static final class Drop {final int id,tier,amount;Drop(Map<String,String> m){id=i(m,"item");tier=i(m,"tier");amount=i(m,"amount");}}
 static {for(Map<String,String> m:Native950BossDataTable.load(KEY,"bindings.tsv")){Binding b=new Binding(m);BINDINGS.put(b.item,b);BOUND.putIfAbsent(b.bound,b);DUNGEON.add(b.item);DUNGEON.add(b.bound);}
  for(Map<String,String> m:Native950BossDataTable.load(KEY,"rewards.tsv"))DROPS.computeIfAbsent(m.get("boss"),k->new ArrayList<>()).add(new Drop(m));
  for(Map<String,String> m:Native950BossDataTable.load(KEY,"chronicles.tsv")){int id=i(m,"item");CHRONICLES[i(m,"part")-1]=id;JOURNALS.add(id);DUNGEON.add(id);}
  for(Map<String,String> m:Native950BossDataTable.load(KEY,"journals.tsv")){int id=i(m,"item");NOTES.put(m.get("boss"),id);JOURNALS.add(id);DUNGEON.add(id);}}
 static int i(Map<String,String> m,String k){return Integer.parseInt(m.get(k));}
 static int arrows(Drop d){return d.id>=16317&&d.id<=16337?16427+(d.id-16317)/2*5:d.id>=16867&&d.id<=16887?16427+(d.id-16867)/2*5:-1;}
 static int weight(int tier,int complexity){return tier<1?10:Math.max(1,250+(int)(90*(tier/5.5f)*(-1+(complexity-1)*.1f)));}
 static Drop roll(String boss,int complexity,Native950BossRandom rng){List<Drop> rows=DROPS.get(boss);if(rows==null||rows.isEmpty())throw new IllegalArgumentException("No floor boss drops: "+boss);int total=0;for(Drop d:rows)total+=weight(d.tier,complexity);int n=rng.between(0,total-1);for(Drop d:rows){n-=weight(d.tier,complexity);if(n<0)return d;}throw new AssertionError();}
 static void verify(){Native950QuestPinFile.verify("/native950/bosses/"+KEY+"/reward-pins.properties");if(DROPS.size()!=30||NOTES.size()!=30||JOURNALS.size()!=60)throw new IllegalStateException("DG reward roster changed");
  for(Binding b:BINDINGS.values()){ItemDefinitions a=Native950CacheItems.definition(b.item),d=Native950CacheItems.definition(b.bound);if(a==null||d==null||!a.name.equalsIgnoreCase(b.name)||!d.name.equalsIgnoreCase(a.name+" (b)")||!Arrays.asList(a.inventoryOptions).contains("Bind"))throw new IllegalStateException("DG binding identity "+b.item);}
  int[] normal={556,555,557,554,558,562,560,565,559,564,9075,561,563,566};for(int i=0;i<normal.length;i++){String name=Native950CacheItems.definition(normal[i]).name;Binding b=BINDINGS.get(17780+i);if(b==null||b.bound!=16091+i||!name.equalsIgnoreCase(b.name))throw new IllegalStateException("Dungeon rune alias "+normal[i]);}
  Binding ecto=BINDINGS.get(61367);if(ecto==null||ecto.bound!=61176||!ecto.name.equalsIgnoreCase(Native950CacheItems.definition(55336).name))throw new IllegalStateException("Dungeon ectoplasm alias");}
}
