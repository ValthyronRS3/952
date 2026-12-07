package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import com.rs.utils.data.parsers.npcs.pojos.NPCStats;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Audit probe: every accepted ranged/magic row plus named candidates, with the style max-hit params. */
public class RangedMagicParamProbe {
    static Object p(NPCDefinitions d,int key){return d==null||d.clientScriptData==null?null:d.clientScriptData.get(key);}
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();NPCStatsDataParser.init();
        Set<Integer> ids=new TreeSet<>(NPCCombatDefinitionsDataParser.getDefinitions().keySet());
        for(int i=2;i<args.length;i++)ids.add(Integer.parseInt(args[i]));
        try(PrintWriter w=new PrintWriter(new FileWriter(args[1]))){
            w.println("id\tname\tlevel\tsize\tstyle\taccepted\treason\thpEngine\tauthoredMaxHit\tattackTicks\tp14\tp26\tp641\tp643\tp965\tp3\tp4\tp29\tp2865\taggressive\tatt\trng\tmag\tdef");
            for(int id:ids){
                NPCDefinitions d;try{d=NPCDefinitions.getNPCDefinitions(id);}catch(RuntimeException e){continue;}
                if(d==null)continue;
                NPCCombatDefinition c=NPCCombatDefinitionsDataParser.getDefinitions().get(id);
                NPCStats s=NPCStatsDataParser.getDefinitions().get(id);
                Native950NpcCombatCatalog.Resolution r=Native950NpcCombatCatalog.inspectRunningCache(id);
                boolean candidate=false;for(int i=2;i<args.length;i++)if(Integer.parseInt(args[i])==id)candidate=true;
                if(!candidate&&(r.profile==null||r.profile.attackStyle==0))continue;
                w.println(id+"\t"+d.name+"\t"+d.combatLevel+"\t"+d.size+"\t"+(c==null?"-":c.attackStyle)+"\t"+(r.profile!=null)+"\t"+r.reason
                    +"\t"+(r.profile==null?(c==null?"-":c.getHitpoints()):r.profile.hp)+"\t"+(c==null?"-":c.getMaxHit())+"\t"+(r.profile==null?"-":r.profile.attackSpeed)
                    +"\t"+p(d,14)+"\t"+p(d,26)+"\t"+p(d,641)+"\t"+p(d,643)+"\t"+p(d,965)+"\t"+p(d,3)+"\t"+p(d,4)+"\t"+p(d,29)+"\t"+p(d,2865)
                    +"\t"+(r.profile==null?"-":r.profile.aggressive)+"\t"+(s==null?"-":s.getAttackLevel())+"\t"+(s==null?"-":s.getRangeLevel())+"\t"+(s==null?"-":s.getMagicLevel())+"\t"+(s==null?"-":s.getDefenceLevel()));
            }
        }
        System.out.println("written "+args[1]);
    }
}
