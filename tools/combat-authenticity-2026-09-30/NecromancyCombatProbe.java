package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
import java.util.TreeMap;

/** Read-only paired950 probe; no actor construction or world startup. */
public final class NecromancyCombatProbe {
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for(int id:new int[]{55480,55484,55486,59354,59356,59357,59360,63638,63639,63640,55540,55542,55348,55468,55488,55490,55492,55494,55496,1127,45543,37064}){
            ItemDefinitions d=Native950CacheItems.definition(id);
            System.out.println("ITEM "+id+" "+d.getName()+" slot="+d.equipSlot+" noted="+d.isNoted()+" "+(d.clientScriptData==null?null:new TreeMap<Integer,Object>(d.clientScriptData)));
        }
        for(int id:new int[]{48293,48296,48299,48302,48303,48304,48305,48306,48307,31820,32342,48311,48312,48313,48397,48350,48396,52064,52076,52075,48407,50075,52069}){
            GeneralRequirementMap d=GeneralRequirementMap.getMap(id);System.out.println("STRUCT "+id+" "+d.getValues());
            int seq=d.getIntValue(2914);if(seq>0)System.out.println("SEQ "+seq+" params="+AnimationDefinitions.getAnimationDefinitions(seq).clientScriptData);
        }
        System.exit(0);
    }
}

