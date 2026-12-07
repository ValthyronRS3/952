package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.*;import java.util.*;
/** SKILLS11P2 construction: item names, inventory options, worn options and a few params. Read-only. */
public final class ItemOpsProbe { public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int i=1;i<a.length;i++){int id=Integer.parseInt(a[i]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
  System.out.println(id+" "+d.getName()+" inv="+Arrays.toString(d.inventoryOptions)+" worn="+Arrays.toString(d.getEquipmentOptions())+" noted="+d.isNoted()+" stack="+d.isStackable());}System.exit(0);} }
