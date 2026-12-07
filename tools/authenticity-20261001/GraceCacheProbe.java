package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;import java.util.*;
public class GraceCacheProbe {public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{44548,44550,44544,53921,29275,29276,51490,51491}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+"\t"+d.getName()+"\t"+Arrays.toString(d.inventoryOptions)+"\t"+Arrays.toString(d.getEquipmentOptions())+"\t"+d.clientScriptData);}System.exit(0);}}

