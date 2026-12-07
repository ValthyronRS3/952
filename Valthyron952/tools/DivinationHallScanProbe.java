import com.rs.cache.Cache;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;
/** SKILLS11 divination: locates the Hall of Memories / Memorial to Guthix objects in the 2721 map and dumps the defs. */
public class DivinationHallScanProbe {
 public static void main(String[] args)throws Exception {
  System.setProperty("valthyron952.npcSpawns","false");System.setProperty("valthyron952.npcSpawns","false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> want=new HashSet<>(Arrays.asList(111372,111373,111374,111375,111376,111377,111410,111412,111421,111427,111428,119368,119369,119370,119345,110281,110282,110283,110284,111669));
  for(int rx=25;rx<=60;rx++)for(int ry=40;ry<=160;ry++){
   int region=(rx<<8)|ry;Region reg;
   try{reg=World.getRegion(region,true);}catch(Throwable t){continue;}
   Collection<WorldObject> objs;try{objs=reg.getObjects().values();}catch(Throwable t){continue;}
   if(objs==null)continue;
   for(WorldObject o:objs){if(!want.contains(o.getId()))continue;com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();
    System.out.println("OBJ "+o.getId()+" "+o.getX()+","+o.getY()+","+o.getPlane()+" type="+o.getType()+" rot="+o.getRotation()+" size="+d.sizeX+"x"+d.sizeY+" "+d.name+" "+Arrays.toString(d.options)+" transforms="+(d.transforms==null?"-":Arrays.toString(d.transforms))+" varbit="+d.configFileId+" var="+d.configId);}
  }
  for(int id:want){com.rs.cache.loaders.ObjectDefinitions d=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);System.out.println("DEF "+id+" "+d.name+" "+Arrays.toString(d.options)+" transforms="+(d.transforms==null?"-":Arrays.toString(d.transforms))+" varbit="+d.configFileId+" var="+d.configId);}
  for(int id=25540;id<=25565;id++){com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);System.out.println("NPC "+id+" "+d.name+" "+Arrays.toString(d.menuOptions)+" size="+d.size+" lvl="+d.combatLevel+" transforms="+(d.transformTo==null?"-":Arrays.toString(d.transformTo))+" vb="+d.varbitId+" v="+d.varId);}
  for(int id=42898;id<=42907;id++){com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" inv="+Arrays.toString(d.inventoryOptions)+" stack="+d.stackable+" note="+d.certId);}
  for(int id:new int[]{39486,39488})  {com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" inv="+Arrays.toString(d.inventoryOptions)+" stack="+d.stackable);}
  System.exit(0);
 }
}
