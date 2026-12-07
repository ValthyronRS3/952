package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;
public final class Native950FletchingProteanProbe{
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{34528,34529,34531,53458,53459,56649,56650,56651,56755,56756,41052,55167}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" ops="+java.util.Arrays.toString(d.inventoryOptions)+" params="+new java.util.TreeMap<>(d.clientScriptData==null?java.util.Collections.emptyMap():d.clientScriptData));for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(id))System.out.println("CAT "+c.id+" root="+c.rootId+" names="+c.namesId+" displays="+java.util.Arrays.toString(c.displayIds));}}
}
