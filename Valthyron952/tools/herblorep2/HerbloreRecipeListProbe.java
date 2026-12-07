package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.nio.file.Paths;

/** Pass-2 dev probe: every admitted Herblore recipe and every Herblore-category cache record (name, level, xp, inputs). */
public final class HerbloreRecipeListProbe {
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        java.util.List<Native950Production.Recipe> rows=new java.util.ArrayList<>();
        Native950Herblore.appendTo(rows);System.out.println("REJECTED "+Native950Herblore.rejected());
        for(Native950Production.Recipe r:rows){
            StringBuilder in=new StringBuilder();
            for(Item i:r.consumed())in.append(ItemDefinitions.getItemDefinitions(i.getId()).name).append(" x").append(i.getAmount()).append("; ");
            System.out.println("ADM\t"+r.produced()[0].getId()+"\t"+ItemDefinitions.getItemDefinitions(r.produced()[0].getId()).name+"\t"+r.level+"\t"+r.xp+"\t"+in);
        }
        for(int id=0;id<70000;id++){
            ItemDefinitions d;try{d=ItemDefinitions.getItemDefinitions(id);}catch(Throwable t){continue;}
            if(d==null||!d.loaded||d.isNoted())continue;
            int cat=d.getCSOpcode(2640,0);
            if(cat!=9&&d.getCSOpcode(2696,0)!=9&&d.getCSOpcode(2698,0)!=9)continue;
            StringBuilder in=new StringBuilder();
            for(int i=0;i<10;i++){int x=d.getCSOpcode(2655+i,0);if(x>0)in.append(ItemDefinitions.getItemDefinitions(x).name).append("[").append(x).append("] x").append(d.getCSOpcode(2665+i,0)).append("; ");}
            for(int i=0;i<10;i++){int s=d.getCSOpcode(2675+i,0);if(s>0)in.append("struct").append(s).append("; ");}
            StringBuilder req=new StringBuilder();
            for(int p=2600;p<2760;p++){if(p>=2640&&p<=2699)continue;int v=d.getCSOpcode(p,Integer.MIN_VALUE);if(v!=Integer.MIN_VALUE)req.append(p).append("=").append(v).append(" ");}
            System.out.println("REC\t"+id+"\t"+d.name+"\tout="+d.getCSOpcode(2989,id)+"\tcat="+cat+"\tlvl="+d.getCSOpcode(2645,0)+"\txp="+d.getCSOpcode(2697,-1)/10.0+"\t"+in+"\t"+req);
        }
    }
}
