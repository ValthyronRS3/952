package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** SKILLS11 slayer: for every family an enabled master assigns, its placed ids and the combat verdict. */
public final class SlayerKillabilityProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World world=Native950World.getInstance();
        world.execute(()->{run();return null;}).get(600,TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() {
        if(com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947SpawnRegions()==0)
            com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Map<Integer,Set<String>> mastersBy=new TreeMap<>();
        Map<Integer,Integer> weightBy=new TreeMap<>();
        for(Native950SlayerAssets.Master m:Native950SlayerAssets.masters().values()){
            if(!m.enabled)continue;
            for(Native950SlayerAssets.Assignment a:Native950SlayerAssets.assignments(m.npcId)){
                mastersBy.computeIfAbsent(a.categoryId,k->new TreeSet<>()).add(m.name);
                weightBy.merge(a.categoryId,a.weight,Integer::sum);
            }
        }
        Map<Integer,Integer> counts=Native950PlacedCreatureIndex.placementCounts();
        Set<Integer> pop=Native950PlacedCreatureIndex.populatedCategories(120);
        int ok=0,bad=0;
        for(int cat:mastersBy.keySet()){
            Set<Integer> fams=Native950SlayerAssets.creditingCategories(cat);
            StringBuilder placed=new StringBuilder(), unplaced=new StringBuilder();
            for(Native950SlayerAssets.Monster mon:Native950SlayerAssets.monsters().values()){
                if(!fams.contains(mon.categoryId)&&!Native950SlayerTaskCredit.credits(cat,mon.npcId))continue;
                Integer c=counts.get(mon.npcId);
                if(c==null){unplaced.append(mon.npcId).append(',');continue;}
                Native950NpcCombatCatalog.Resolution r=Native950PlacedCreatureIndex.resolution(mon.npcId);
                NPCDefinitions d=NPCDefinitions.getNPCDefinitions(mon.npcId);
                placed.append(' ').append(mon.npcId).append('[').append(d==null?"?":d.name).append(" cl").append(d==null?0:d.combatLevel)
                      .append(" x").append(c).append(' ').append(r==null?"ERR":r.profile!=null?"OK":r.reason).append(']');
            }
            boolean k=pop.contains(cat);
            if(k)ok++;else bad++;
            System.out.println("CAT\t"+cat+"\t"+Native950SlayerAssets.categoryName(cat)+"\t"+(k?"KILLABLE":"UNKILLABLE")+"\tw="+weightBy.get(cat)+"\t"+mastersBy.get(cat)
                +"\tplaced:"+placed+"\tunplaced:"+unplaced);
        }
        System.out.println("SUMMARY killable="+ok+" unkillable="+bad);
    }
}
