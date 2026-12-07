import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;
public class TutorialCacheProbe{public static void main(String[]a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
for(int id=25273;id<=25288;id++){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println("NPC\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions)+"\tvar="+d.varbitId+","+d.varId+" forms="+Arrays.toString(d.transformTo)+" params="+d.clientScriptData);}
for(int id:new int[]{31406,31407,22114}){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);System.out.println("NPC\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.menuOptions));}
for(int id=42297;id<=42315;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.inventoryOptions)+" params="+d.clientScriptData);}
for(String t:new String(Files.readAllBytes(Paths.get(a[1])),"ASCII").trim().split(",")){int id=Integer.parseInt(t);ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);if(!"null".equals(d.name)||d.transforms!=null)System.out.println("OBJ\t"+id+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\tvar="+d.configFileId+","+d.configId+" forms="+Arrays.toString(d.transforms));}
System.exit(0);}}
