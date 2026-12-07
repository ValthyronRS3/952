package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;
public final class Native950NecklaceProbe {
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{21525,21526,1733,1734}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" "+java.util.Arrays.toString(d.inventoryOptions)+" "+d.clientScriptData);Native950HerbloreBagProbe.pin("item",19,8,id);}}
}
