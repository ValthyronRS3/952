package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.Paths;
public final class Native950PortableFletcherProbe{
 public static void main(String[]args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{35227,106598,106599,106600}){if(id<65535){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" inv="+java.util.Arrays.toString(d.inventoryOptions)+" params="+d.clientScriptData);}else{ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);System.out.println(id+" "+d.name+" ops="+java.util.Arrays.toString(d.options)+" trans="+java.util.Arrays.toString(d.transforms)+" vb="+d.configFileId+" vp="+d.configId);}}for(Native950Production.Recipe r:Native950FletchingRecipes.rows()){System.out.print(r.produced()[0].getId()+" "+r.productName()+" in=");for(com.rs.game.item.Item i:r.consumed())System.out.print(i.getId()+":"+i.getAmount()+" "+Native950Production.name(i.getId())+";");System.out.println(" tools="+java.util.Arrays.toString(r.tools()));}}
}

