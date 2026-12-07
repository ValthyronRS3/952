package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;
public final class Native950ProductionProteanProbe{
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id=0;id<64000;id++){if(!(id>=53120&&id<=53143||id>=56678&&id<=56700||id==31350||id==56606||id==33740||id==56646))continue;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" ops="+java.util.Arrays.toString(d.inventoryOptions)+" params="+new java.util.TreeMap<>(d.clientScriptData==null?java.util.Collections.emptyMap():d.clientScriptData));for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(id))System.out.println("CAT "+c.id+" root="+c.rootId+" names="+c.namesId+" displays="+java.util.Arrays.toString(c.displayIds));}}
}
