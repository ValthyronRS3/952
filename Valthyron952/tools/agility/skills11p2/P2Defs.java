import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.*;
import java.util.*;

/** SKILLS11P2 agility: object (o123) / npc (n123) definition summary: name, options, size, varbit/varp transforms. */
public class P2Defs {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int i=1;i<a.length;i++){String k=a[i];int id=Integer.parseInt(k.substring(1));
   if(k.charAt(0)=='o'){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
    System.out.println(k+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\t"+d.sizeX+"x"+d.sizeY+(d.transforms!=null&&d.transforms.length>0?"\tvarbit="+d.configFileId+" varp="+d.configId+" to="+Arrays.toString(d.transforms):""));}
   else if(k.charAt(0)=='i'){com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
    System.out.println(k+"\t"+d.getName()+"\tinv="+Arrays.toString(d.inventoryOptions)+"\tground="+Arrays.toString(d.groundOptions));}
   else{NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);
    System.out.println(k+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\tsize "+d.size);}
  }
  System.exit(0);
 }
}
