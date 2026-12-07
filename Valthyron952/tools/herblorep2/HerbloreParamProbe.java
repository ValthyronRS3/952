package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
/** Pass-2 dev probe: dump every param of the given item ids. */
public final class HerbloreParamProbe {
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for(int i=1;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            StringBuilder s=new StringBuilder(id+" "+d.name+" opts="+java.util.Arrays.toString(d.inventoryOptions)+" :");
            if(d.clientScriptData!=null)for(Object k:new java.util.TreeMap<>(d.clientScriptData).keySet())s.append(" ").append(k).append("=").append(d.clientScriptData.get(k));
            System.out.println(s);}
    }
}
