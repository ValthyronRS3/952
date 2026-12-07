package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.TreeMap;
public final class ConjureConnectionProbe {
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{55211,55212,55213,55332,55333,55334,55335}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println(id+"\t"+d.name+"\tslot="+d.equipSlot+"\tnoted="+d.isNoted()+"\tparams="+new TreeMap<Integer,Object>(d.clientScriptData));}System.exit(0);}
}
