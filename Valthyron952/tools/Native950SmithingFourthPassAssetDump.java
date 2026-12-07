import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.ObjectDefinitions;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.security.MessageDigest;import java.util.*;import java.util.regex.*;
/** Fourth-pass Smithing asset dump: primal/burial anvil rows, extra smelting rows, station objects and SHA-256 pins from the paired 950 cache.
 *  Usage: Native950SmithingFourthPassAssetDump <cache> <legacy roster json> <out rows json> <out pins properties> */
public final class Native950SmithingFourthPassAssetDump {
 static final TreeSet<Integer> items=new TreeSet<>(),structs=new TreeSet<>(),objects=new TreeSet<>(),sequences=new TreeSet<>();
 static String sha(int index,int shift,int id)throws Exception{byte[] b=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(b==null)return null;StringBuilder h=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))h.append(String.format("%02x",x&255));return h.toString();}
 static int familyBar(int id,int depth){if(id<1||depth>6)return -1;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded)return -1;
  for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s<=0)continue;RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);int bar=m.getIntValue(2656);if(bar>0)return bar;}
  int base=d.getCSOpcode(7806,0);if(base>0)return familyBar(base,depth+1);int in=d.getCSOpcode(2655,0);if(in>0)return familyBar(in,depth+1);return -1;}
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<Integer> legacy=new HashSet<>();Matcher mm=Pattern.compile("\"id\":[ ]*([0-9]+)").matcher(new String(Files.readAllBytes(Paths.get(a[1])),StandardCharsets.UTF_8));while(mm.find())legacy.add(Integer.parseInt(mm.group(1)));
  StringBuilder json=new StringBuilder("{\n  \"rows\": [\n");int rows=0,primal=0,burial=0,sets=0,skipped47066=0;List<String> log=new ArrayList<>();
  for(int id=0;id<70000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.clientScriptData==null)continue;
   if(d.certTemplateId>=0||d.lendTemplateId>=0||d.bindTemplateId>=0||d.shardTemplateId>=0)continue;
   if(d.getCSOpcode(2640,0)!=14||d.getCSOpcode(2641,0)!=62)continue;int station=d.getCSOpcode(2646,0);if(station!=187&&station!=188)continue;
   if(legacy.contains(id)||d.getCSOpcode(2642,0)!=0||d.getCSOpcode(2698,0)!=0)continue;
   int level=d.getCSOpcode(2645,0);if(station==187&&level!=100&&id!=47071)continue;
   boolean metalBank=false;LinkedHashMap<Integer,Integer> inputs=new LinkedHashMap<>();
   for(int i=0;i<10;i++){int in=d.getCSOpcode(2655+i,0),n=d.getCSOpcode(2665+i,0);if(in==47066)metalBank=true;if(in>0)inputs.merge(in,n,Integer::sum);}
   if(metalBank){skipped47066++;log.add("skip metal-bank row "+id+" "+d.name);continue;}
   int bar=familyBar(id,0);if(bar<1)throw new IllegalStateException("No family bar for "+id);
   for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s<=0)continue;RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);int in=m.getIntValue(2656),n=m.getIntValue(2666);if(in!=bar||m.getIntValue(7763)!=bar||n<1)throw new IllegalStateException("Unexpected struct "+s+" on "+id);inputs.merge(in,n,Integer::sum);structs.add(s);}
   int tool=d.getCSOpcode(2650,0);boolean isBurial=d.getCSOpcode(7803,0)==1,isSet=isBurial&&d.getCSOpcode(7806,0)==0&&inputs.size()==5;
   int total=0;for(int n:inputs.values())total+=n;if(total>27)throw new IllegalStateException("Too many inputs "+id);
   ItemDefinitions barDef=ItemDefinitions.getItemDefinitions(bar);int tier=barDef.getCSOpcode(2645,0);
   if(rows>0)json.append(",\n");
   json.append("    {\"id\": ").append(id).append(", \"name\": \"").append(d.name.replace("\"","\\\"")).append("\", \"bar\": ").append(bar).append(", \"tier\": ").append(tier).append(", \"level\": ").append(level)
       .append(", \"xp\": ").append(d.getCSOpcode(2697,-1)/10.0).append(", \"progress\": ").append(d.getCSOpcode(7801,0)).append(", \"upgrade\": ").append(d.getCSOpcode(7804,0)).append(", \"quantity\": ").append(d.getCSOpcode(2653,1))
       .append(", \"station\": ").append(station).append(", \"tool\": ").append(tool).append(", \"burial\": ").append(isBurial).append(", \"set\": ").append(isSet).append(", \"inputs\": [");
   boolean first=true;for(Map.Entry<Integer,Integer> e:inputs.entrySet()){if(!first)json.append(", ");first=false;json.append("{\"id\": ").append(e.getKey()).append(", \"amount\": ").append(e.getValue()).append("}");items.add(e.getKey());}
   json.append("]}");rows++;items.add(id);items.add(bar);if(tool>0)items.add(tool);if(station==188)burial++;if(level==100&&station==187)primal++;if(isSet)sets++;
  }
  json.append("\n  ]\n}\n");Files.write(Paths.get(a[2]),json.toString().getBytes(StandardCharsets.UTF_8));
  // Smelting additions: primal 57435, platinum 59210, iron/steel ingots 47072/47074, cannonball 2, silver/gold already pinned.
  for(int id:new int[]{57435,59210,47072,47074,2}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);items.add(id);
   for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s<=0)continue;structs.add(s);RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);int in=m.getIntValue(2656);if(in>0)items.add(in);}
   for(int i=0;i<3;i++){int t=d.getCSOpcode(2650+i,0);if(t>0)items.add(t);}
   log.add("smelt "+id+" "+d.name+" level="+d.getCSOpcode(2645,0)+" xp="+d.getCSOpcode(2697,0)+" qty="+d.getCSOpcode(2653,1)+" cat="+d.getCSOpcode(2641,0)+" station="+d.getCSOpcode(2646,0)+" tool="+d.getCSOpcode(2650,0)+" stackable="+d.isStackable());}
  items.add(59903);
  for(int id:new int[]{113259,113260,113263,113264,125136,112738,113267,113268,120051}){ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(id);objects.add(id);log.add("object "+id+" "+o.name+" "+Arrays.toString(o.options)+" size="+o.sizeX+"x"+o.sizeY+" transforms="+(o.transforms==null?"none":"yes"));}
  for(int id:new int[]{24976,22143}){String h=sha(20,7,id);log.add("sequence "+id+" "+(h==null?"MISSING":"present "+h.substring(0,12)));if(h!=null&&id==24976)sequences.add(id);}
  StringBuilder pins=new StringBuilder("# Fourth-pass Smithing pins: primal/burial anvil products and inputs, extra furnace products, forge/burial stations, reheat animation. Generated by tools/Native950SmithingFourthPassAssetDump.java from the paired 950 cache.\n");
  for(int id:items){String h=sha(19,8,id);if(h==null)throw new IllegalStateException("Missing item "+id);pins.append("item.").append(id).append('=').append(h).append('\n');}
  for(int id:structs){String h=sha(22,5,id);if(h==null)throw new IllegalStateException("Missing struct "+id);pins.append("struct.").append(id).append('=').append(h).append('\n');}
  for(int id:objects){String h=sha(16,8,id);if(h==null)throw new IllegalStateException("Missing object "+id);pins.append("object.").append(id).append('=').append(h).append('\n');}
  for(int id:sequences){pins.append("sequence.").append(id).append('=').append(sha(20,7,id)).append('\n');}
  Files.write(Paths.get(a[3]),pins.toString().getBytes(StandardCharsets.UTF_8));
  for(String s:log)System.out.println(s);
  System.out.println("rows="+rows+" primal="+primal+" burial="+burial+" sets="+sets+" skipped47066="+skipped47066+" items="+items.size()+" structs="+structs.size()+" objects="+objects.size()+" sequences="+sequences.size());
 }
}
