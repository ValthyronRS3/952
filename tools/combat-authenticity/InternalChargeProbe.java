package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public final class InternalChargeProbe { public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));int count=0;
 for(int id=0;id<=Native950ItemCatalog.MAX_ITEM_ID;id++){ItemDefinitions d=Native950CacheItems.definition(id);if(d==null||!d.loaded||d.isNoted()||d.getCSOpcode(5772,0)==0)continue;count++;
 System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" params="+new TreeMap<Integer,Object>(d.clientScriptData));
 }
 System.out.println("COUNT "+count);for(int id:new int[]{28608,28611,28614,28617,28620,28623,36482,36483,36484,36485,36486,36487,43186,43187}){ItemDefinitions d=Native950CacheItems.definition(id);if(d!=null)System.out.println("EXTRA "+id+" "+d.name+" params="+d.clientScriptData);}System.exit(0);}}
