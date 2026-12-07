package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Pass-2 dev probe: Flash Powder Factory object definitions (multiloc children, options) and Brian O'Richard. */
public final class FlashFactoryDefProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id=64630;id<=64700;id++){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
   System.out.println("OBJ "+id+" "+d.name+" "+Arrays.toString(d.options)+" size="+d.sizeX+"x"+d.sizeY+" varbit="+d.configFileId+" varp="+d.configId+" children="+Arrays.toString(d.transforms));}
  NPCDefinitions n=NPCDefinitions.getNPCDefinitions(14706);System.out.println("NPC 14706 "+n.name+" "+Arrays.toString(n.menuOptions));
 }
}
