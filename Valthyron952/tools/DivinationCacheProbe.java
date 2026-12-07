import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.*;
import java.util.*;
public class DivinationCacheProbe {
  static String params(ItemDefinitions d){StringBuilder sb=new StringBuilder();if(d.clientScriptData==null)return "";for(Map.Entry<Integer,Object> e:new TreeMap<>(d.clientScriptData).entrySet())sb.append(e.getKey()).append('=').append(e.getValue()).append(' ');return sb.toString();}
  static void alts(ItemDefinitions d){if(d.clientScriptData==null)return;for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s>0){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(s);StringBuilder alt=new StringBuilder();for(int n=0;n<10;n++){int in=m.getIntValue(2655+n),am=m.getIntValue(2665+n);if(in>0&&in<65535)alt.append(in).append('x').append(am).append(' ');}System.out.println("   struct "+s+": "+alt);}}}
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    int max=63740;
    System.out.println("== ITEMS with production category 26 (2640) or output category 26 (2696) ==");
    for(int id=0;id<=max;id++){
      ItemDefinitions d;
      try{ d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}
      if(d==null||!d.loaded||d.clientScriptData==null)continue;
      int cat=d.getCSOpcode(2640,0),ocat=d.getCSOpcode(2696,0);
      if(cat!=26&&ocat!=26)continue;
      System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.inventoryOptions)+"\tstack="+d.isStackable()+"\t"+params(d));
      alts(d);
    }
    System.out.println("== KEY ITEMS ==");
    List<Integer> keys=new ArrayList<>();
    for(int id=29313;id<=29324;id++)keys.add(id);for(int id=29384;id<=29406;id++)keys.add(id);for(int id=29373;id<=29383;id++)keys.add(id);
    for(int id:new int[]{31312,31325,31326,31327,29293,51489,38612,38617,38622,29189,29199,31310,31311})keys.add(id);
    for(int id:keys){ItemDefinitions d;try{d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}if(d==null||!d.loaded)continue;
      System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.inventoryOptions)+"\tstack="+d.isStackable()+"\tnoted="+d.isNoted()+"\t"+params(d));alts(d);}
    System.out.println("== NPCS ==");
    List<Integer> npcs=new ArrayList<>();npcs.add(612);for(int id=4603;id<=4607;id++)npcs.add(id);for(int id=13614;id<=13627;id++)npcs.add(id);for(int id=18136;id<=18205;id++)npcs.add(id);npcs.add(18671);npcs.add(18672);for(int id=31273;id<=31284;id++)npcs.add(id);
    for(int id:npcs){NPCDefinitions d;try{d=NPCDefinitions.getNPCDefinitions(id);}catch(Throwable t){System.out.println(id+" failed "+t);continue;}if(d==null)continue;
      StringBuilder p=new StringBuilder();if(d.clientScriptData!=null)for(Map.Entry<Integer,Object> e:new TreeMap<>(d.clientScriptData).entrySet())p.append(e.getKey()).append('=').append(e.getValue()).append(' ');
      System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\tsize="+d.size+"\tmove="+d.movementCapabilities+"\tcombat="+d.combatLevel+"\tvarbit="+d.varbitId+"\ttransforms="+(d.transformTo==null?"null":Arrays.toString(d.transformTo))+"\tparams="+p);}
    System.out.println("== OBJECTS ==");
    for(int id:new int[]{2342,66523,87306,89975,93489,93495,110307,119345}){ObjectDefinitions d;try{d=ObjectDefinitions.getObjectDefinitions(id);}catch(Throwable t){System.out.println(id+" failed "+t);continue;}if(d==null)continue;
      System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\tsize="+d.sizeX+"x"+d.sizeY+"\ttransforms="+(d.transforms==null?"null":Arrays.toString(d.transforms))+"\tvarbit="+d.configFileId+"\tvarp="+d.configId);}
    System.out.println("== OBJECTS named like wisp/rift/divine ==");
    for(int id=0;id<140261;id++){ObjectDefinitions d;try{d=ObjectDefinitions.getObjectDefinitions(id);}catch(Throwable t){continue;}if(d==null||!d.loaded||d.name==null)continue;String n=d.name.toLowerCase(Locale.ROOT);
      boolean convert=false;if(d.options!=null)for(String o:d.options)if(o!=null&&(o.startsWith("Convert")||o.equals("Empower")))convert=true;
      if(convert||n.contains("energy rift")||n.startsWith("divine ")||n.contains("wisp"))System.out.println(id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\tsize="+d.sizeX+"x"+d.sizeY+"\ttransforms="+(d.transforms!=null));}
    System.exit(0);
  }
}
