package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.util.*;

/** Dumps the admitted Crafting rows (family counts plus every row) for the fourth-pass report. */
public class CraftingRowDump950 {
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950CraftingAssets.verifyAll();
        List<Native950Production.Recipe> rows=Native950Crafting.recipes();
        Map<String,Integer> families=new TreeMap<>();
        for(Native950Production.Recipe r:rows){
            String family=r.label.substring(0,r.label.indexOf(':'));
            families.put(family,families.getOrDefault(family,0)+1);
        }
        boolean verbose=a.length>1&&a[1].equals("rows");
        if(verbose)for(Native950Production.Recipe r:rows){
            StringBuilder in=new StringBuilder();for(Item i:r.consumed())in.append(i.getId()).append("x").append(i.getAmount()).append(" ");
            StringBuilder out=new StringBuilder();for(Item i:r.produced())out.append(i.getId()).append("x").append(i.getAmount()).append(" ");
            System.out.println(r.label+"\tlvl="+r.level+"\txp="+r.xp+"\tanim="+r.animation+"\tdelay="+r.delay
                +"\tin="+in+"\tout="+out+"\ttools="+Arrays.toString(r.tools())
                +"\treq="+r.requirementSkill()+"/"+r.requirementLevel()
                +"\trewardSkill="+Native950CraftingFourthPass.rewardSkill(r));
        }
        System.out.println("TSV rows declared: "+Native950CraftingFourthPass.rowCount()+", admitted extra: "+Native950CraftingFourthPass.extra().size());
        System.out.println("families: "+families);
        System.out.println("TOTAL Crafting recipes: "+rows.size());
        System.out.println("Production recipes: "+Native950Production.recipes().size());
    }
}
