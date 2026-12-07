package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
/** Pass-2 dev probe: recipes paired for two item ids. */
public final class HerblorePairProbe {
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for(int i=1;i+1<a.length;i+=2){int x=Integer.parseInt(a[i]),y=Integer.parseInt(a[i+1]);
            for(Native950Production.Recipe r:Native950Production.pair(x,y))System.out.println(x+"+"+y+": "+r.label+" skill="+r.skill+" lvl="+r.level+" xp="+r.xp+" out="+r.produced()[0].getId()+"x"+r.produced()[0].getAmount());
            System.out.println(x+"+"+y+" done");}
    }
}
