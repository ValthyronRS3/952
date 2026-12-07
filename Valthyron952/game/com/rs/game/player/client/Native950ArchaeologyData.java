package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.Skills;
import java.io.*;import java.util.*;
/**
 * Fourth-pass Archaeology tables. Every identity is a pinned 950 cache id; every rate, level and XP
 * value comes either from the cache params (restorations, screening levels, material levels) or from
 * the RS3 wiki tables baked into resources/native950/archaeology-*.tsv. Reloaded whenever the cache
 * store changes so a re-initialised read-only cache never serves stale rows.
 */
final class Native950ArchaeologyData {
 private Native950ArchaeologyData(){}
 /** One excavation hotspot: wiki rates, cache identities. */
 static final class Hotspot {
  final int[] objects;final String name,digsite;final int level,hitpoints,soil;
  final double successXp,failXp,artefactXp,uncoverXp;
  final int[] materials,materialWeights,artefacts,artefactWeights;final int materialTotal,artefactTotal;
  Hotspot(int[] objects,String name,int level,double successXp,double failXp,double artefactXp,double uncoverXp,
          int hitpoints,int soil,int[] materials,int[] materialWeights,int[] artefacts,int[] artefactWeights,String digsite){
   this.objects=objects;this.name=name;this.level=level;this.successXp=successXp;this.failXp=failXp;this.artefactXp=artefactXp;
   this.uncoverXp=uncoverXp;this.hitpoints=hitpoints;this.soil=soil;this.materials=materials;this.materialWeights=materialWeights;
   this.artefacts=artefacts;this.artefactWeights=artefactWeights;this.digsite=digsite;
   int m=0,a=0;for(int w:materialWeights)m+=w;for(int w:artefactWeights)a+=w;materialTotal=m;artefactTotal=a;
  }
 }
 /**
  * One material cache: a single material, never an artefact (wiki Material caches). The wiki's
  * Archaeology training page says a cache's experience "won't match that of excavation hotspots,
  * because no artefacts can be found at caches", but publishes no per-cache rates, so each cache
  * borrows the success/fail experience and soil of the lowest-level hotspot that yields the same
  * material - stated as an approximation in reports/archaeology.md.
  */
 static final class Cache2 {
  final int object,material;final String name;Hotspot source;
  Cache2(int object,int material,String name){this.object=object;this.material=material;this.name=name;}
 }
 /** One screening row: raw soil item, level gate and the hotspots whose soil it is. */
 static final class Soil {final int item,recipe,level;final String name;final List<Hotspot> sources=new ArrayList<>();
  Soil(int item,int recipe,int level,String name){this.item=item;this.recipe=recipe;this.level=level;this.name=name;}}
 /** Where a hotspot object is spawned when its region loads. */
 static final class Placement {final int region,object,x,y,plane;Placement(int region,int object,int x,int y,int plane){this.region=region;this.object=object;this.x=x;this.y=y;this.plane=plane;}}

 private static Object store;
 private static List<Hotspot> hotspots;private static Map<Integer,Hotspot> byObject;
 private static int[] materialIds;private static int[] materialLevels;private static String[] materialNames;
 private static Map<Integer,Cache2> caches;private static int[] depleted;
 private static List<Soil> soils;private static Map<Integer,Soil> soilByItem;
 private static Map<Integer,List<Placement>> placements;

 static synchronized void load(){
  if(Cache.STORE==null)throw new IllegalStateException("Archaeology tables need the 950 cache");
  if(store==Cache.STORE&&hotspots!=null)return;
  List<Hotspot> rows=new ArrayList<>();Map<Integer,Hotspot> index=new LinkedHashMap<>();
  for(String[] c:tsv("archaeology-hotspots-950.tsv",12)){
   int[] objects=ints(c[0],",");int level=Integer.parseInt(c[2]);int hp=Integer.parseInt(c[7]);int soil=Integer.parseInt(c[8]);
   if(level<1||level>120||hp<1||hp>1000000)throw new IllegalStateException("Bad Archaeology hotspot row "+c[1]);
   int[][] mats=weights(c[9]),arts=weights(c[10]);
   List<Integer> kept=new ArrayList<>();for(int id:objects)if(Native950ArchaeologyAssets.pin("object",id))kept.add(id);
   if(kept.isEmpty()||mats[0].length==0||arts[0].length==0)continue;
   if(soil!=0&&!Native950ArchaeologyAssets.item(soil))soil=0;
   Hotspot h=new Hotspot(ints(kept),c[1],level,dbl(c[3]),dbl(c[4]),dbl(c[5]),dbl(c[6]),hp,soil,mats[0],mats[1],arts[0],arts[1],c[11]);
   rows.add(h);for(int id:h.objects)index.put(id,h);
  }
  if(rows.size()<50)throw new IllegalStateException("Archaeology hotspot table lost rows: "+rows.size());
  List<int[]> materials=new ArrayList<>();List<String> names=new ArrayList<>();
  for(String[] c:tsv("archaeology-materials-950.tsv",4)){
   int slot=Integer.parseInt(c[0]),id=Integer.parseInt(c[1]),level=Integer.parseInt(c[3]);
   if(slot!=materials.size())throw new IllegalStateException("Archaeology material slots must be dense and append-only");
   ItemDefinitions d=Native950ArchaeologyAssets.item(id)?ItemDefinitions.getItemDefinitions(id):null;
   if(d==null||!c[2].equals(d.name)||d.getCSOpcode(770,-1)!=Skills.ARCHAEOLOGY||d.getCSOpcode(771,0)!=level)
    throw new IllegalStateException("Archaeology material changed: "+id+" "+c[2]);
   materials.add(new int[]{id,level});names.add(d.name);
  }
  if(materials.size()<4||materials.get(0)[0]!=49444||materials.get(3)[0]!=49514)throw new IllegalStateException("Archaeology material slots reordered");
  int[] ids=new int[materials.size()],levels=new int[materials.size()];
  for(int i=0;i<materials.size();i++){ids[i]=materials.get(i)[0];levels[i]=materials.get(i)[1];}
  Map<String,Integer> byName=new HashMap<>();for(int i=0;i<ids.length;i++)byName.put(names.get(i).toLowerCase(Locale.ROOT),ids[i]);
  Map<Integer,Cache2> found=new LinkedHashMap<>();List<Integer> spent=new ArrayList<>();
  for(int id=115000;id<=140252;id++){
   if(!Native950ArchaeologyAssets.pin("object",id))continue;ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   if(d==null||!d.loaded||d.name==null||!d.name.startsWith("Material cache")||d.transforms!=null)continue;
   if(d.name.equals("Material cache (depleted)")){spent.add(id);continue;}
   if(d.options==null||d.options.length<1||!"Excavate".equals(d.options[0]))continue;
   int open=d.name.indexOf('('),close=d.name.lastIndexOf(')');if(open<0||close<open)continue;
   Integer material=byName.get(d.name.substring(open+1,close).toLowerCase(Locale.ROOT));
   if(material!=null)found.put(id,new Cache2(id,material,d.name));
  }
  List<Soil> soilRows=new ArrayList<>();Map<Integer,Soil> soilIndex=new LinkedHashMap<>();
  for(int id=49000;id<=62000;id++){
   if(!Native950ArchaeologyAssets.item(id))continue;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   if(d.getCSOpcode(2640,0)!=28||d.getCSOpcode(2641,0)!=64||d.getCSOpcode(2646,0)!=2||d.getCSOpcode(2696,0)!=28)continue;
   int raw=d.getCSOpcode(2655,0),level=d.getCSOpcode(2645,0);
   if(raw<1||level<1||level>120||!Native950ArchaeologyAssets.item(raw)||soilIndex.containsKey(raw))continue;
   Soil s=new Soil(raw,id,level,ItemDefinitions.getItemDefinitions(raw).name);soilRows.add(s);soilIndex.put(raw,s);
  }
  for(Hotspot h:rows){Soil s=soilIndex.get(h.soil);if(s!=null)s.sources.add(h);}
  for(Cache2 c:found.values())for(Hotspot h:rows){
   boolean yields=false;for(int id:h.materials)if(id==c.material)yields=true;
   if(yields&&(c.source==null||h.level<c.source.level))c.source=h;
  }
  Map<Integer,List<Placement>> spawn=new LinkedHashMap<>();
  for(String[] c:tsv("archaeology-placements-950.tsv",7)){
   int region=Integer.parseInt(c[0]),object=Integer.parseInt(c[1]),x=Integer.parseInt(c[2]),y=Integer.parseInt(c[3]),plane=Integer.parseInt(c[4]);
   // The anchor may sit just outside the announced region; the runtime searches for a free tile
   // inside `region` from there, exactly as the third pass did for the two Campus hotspots.
   if(!index.containsKey(object)||plane<0||plane>3||region<0||region>0xffff||x<0||y<0)continue;
   List<Placement> list=spawn.get(region);if(list==null)spawn.put(region,list=new ArrayList<>());
   list.add(new Placement(region,object,x,y,plane));
  }
  hotspots=Collections.unmodifiableList(rows);byObject=Collections.unmodifiableMap(index);
  materialIds=ids;materialLevels=levels;materialNames=names.toArray(new String[0]);
  caches=Collections.unmodifiableMap(found);depleted=ints(spent);
  soils=Collections.unmodifiableList(soilRows);soilByItem=Collections.unmodifiableMap(soilIndex);
  placements=Collections.unmodifiableMap(spawn);
  store=Cache.STORE;
 }
 static List<Hotspot> hotspots(){load();return hotspots;}
 static Hotspot hotspot(int objectId){load();return byObject.get(objectId);}
 static int[] materialIds(){load();return materialIds;}
 static int materialLevel(int slot){load();return slot>=0&&slot<materialLevels.length?materialLevels[slot]:0;}
 static String materialName(int slot){load();return slot>=0&&slot<materialNames.length?materialNames[slot]:"?";}
 static Cache2 cache(int objectId){load();return caches.get(objectId);}
 static Collection<Cache2> caches(){load();return caches.values();}
 static int[] depletedCaches(){load();return depleted;}
 static List<Soil> soils(){load();return soils;}
 static Soil soil(int itemId){load();return soilByItem.get(itemId);}
 static List<Placement> placements(int region){load();List<Placement> list=placements.get(region);return list==null?Collections.<Placement>emptyList():list;}

 private static List<String[]> tsv(String resource,int columns){
  List<String[]> rows=new ArrayList<>();
  try(BufferedReader in=new BufferedReader(Native950ArchaeologyAssets.reader(resource))){
   for(String line=in.readLine();line!=null;line=in.readLine()){
    if(line.isEmpty()||line.charAt(0)=='#')continue;String[] c=line.split("\t",-1);
    if(c.length<columns)throw new IllegalStateException("Malformed "+resource+": "+line);
    rows.add(c);
   }
  }catch(IOException e){throw new IllegalStateException(e);}
  if(rows.isEmpty())throw new IllegalStateException("Empty "+resource);return rows;
 }
 private static double dbl(String s){double v=Double.parseDouble(s.trim());if(!(v>=0)||v>1000000)throw new IllegalStateException("Bad Archaeology XP "+s);return v;}
 private static int[] ints(String s,String sep){String[] parts=s.split(sep);int[] out=new int[parts.length];for(int i=0;i<parts.length;i++)out[i]=Integer.parseInt(parts[i].trim());return out;}
 private static int[] ints(List<Integer> list){int[] out=new int[list.size()];for(int i=0;i<out.length;i++)out[i]=list.get(i);return out;}
 /** "id:weight;id:weight" -> {ids, weights}, dropping entries whose item is not a pinned950 item. */
 private static int[][] weights(String field){
  List<Integer> ids=new ArrayList<>(),w=new ArrayList<>();
  for(String part:field.split(";")){
   if(part.trim().isEmpty())continue;String[] kv=part.split(":");
   int id=Integer.parseInt(kv[0].trim()),weight=kv.length>1?Integer.parseInt(kv[1].trim()):1;
   if(weight<1||weight>1000000||!Native950ArchaeologyAssets.item(id))continue;
   ids.add(id);w.add(weight);
  }
  return new int[][]{ints(ids),ints(w)};
 }
}
