import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;
/** QUESTS10 necromancy: dumps npc/object/item definitions (names, options, multi tables, params). */
public class NecroDefs { public static void main(String[] a) throws Exception { Cache.initFlatReadOnly(Paths.get(a[0]));
 String kind=a[1];
 for (String s : a[2].split(",")) { int id=Integer.parseInt(s);
  if(kind.equals("npc")){ NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
   System.out.println("npc "+id+" "+d.name+" opts="+Arrays.toString(d.menuOptions)+" lvl="+d.combatLevel+" size="+d.size+" vb="+d.varbitId+" vp="+d.varId+" tf="+Arrays.toString(d.transformTo)+" params="+d.clientScriptData);
  } else if(kind.equals("obj")){ ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   StringBuilder b=new StringBuilder(); if(d.transforms!=null) for(int t:d.transforms){ if(t<0){b.append("-1 ");continue;} ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(t); b.append(t+":"+c.name+Arrays.toString(c.options)+" "); }
   System.out.println("obj "+id+" "+d.name+" "+Arrays.toString(d.options)+" vb="+d.configFileId+" cfg="+d.configId+" size="+d.sizeX+"x"+d.sizeY+" [" +b+"]");
  } else { ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println("item "+id+" "+d.getName()+" inv="+Arrays.toString(d.inventoryOptions)+" stack="+d.isStackable()+" params="+d.clientScriptData);
  } } System.exit(0);} }
