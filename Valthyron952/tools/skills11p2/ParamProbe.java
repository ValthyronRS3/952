import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;
public final class ParamProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int i=1;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" 2821="+d.getCSOpcode(2821,-1)+" 2870="+d.getCSOpcode(2870,-1)+" equipSlot="+d.equipSlot+" csd="+(d.clientScriptData==null?"null":d.clientScriptData.size()));}}}
