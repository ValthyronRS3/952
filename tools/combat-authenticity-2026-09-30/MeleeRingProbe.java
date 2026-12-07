package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public final class MeleeRingProbe{public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{51469,51470,53373}){ItemDefinitions d=Native950CacheItems.definition(id);System.out.println("ITEM "+id+" "+d.name+" slot="+d.equipSlot+" options="+Arrays.toString(d.inventoryOptions)+" params="+new TreeMap<Integer,Object>(d.clientScriptData));}System.exit(0);}}
