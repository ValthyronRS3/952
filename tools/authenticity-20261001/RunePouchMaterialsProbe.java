package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public class RunePouchMaterialsProbe {public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{47661,52329,1763,1767,1765,1771,1773,1769,6955,4622,3188}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+"\t"+d.getName()+"\t"+Arrays.toString(d.inventoryOptions)+"\t"+Arrays.toString(d.getEquipmentOptions())+"\t"+d.clientScriptData);}System.exit(0);}}
