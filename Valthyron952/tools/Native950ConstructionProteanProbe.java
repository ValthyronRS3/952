package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;import java.util.*;
/** Shape of the protean Construction product items versus a real furniture item. Read-only. */
public final class Native950ConstructionProteanProbe {
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int id:new int[]{55168,55169,55177,56719,61929,61977}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
   System.out.println(id+"\t"+d.name+"\tvalue="+d.getValue()+"\tstack="+d.isStackable()+"\tnoted="+d.certId
     +"\tinvOpts="+Arrays.toString(d.inventoryOptions)+"\tgroundOpts="+Arrays.toString(d.groundOptions)
     +"\tlevel="+d.getCSOpcode(2645,0)+"\txp10="+d.getCSOpcode(2697,0)+"\tcount2653="+d.getCSOpcode(2653,-1)
     +"\tticks5446="+d.getCSOpcode(5446,-1)+"\tcat="+d.itemCategory);}
 }
}
