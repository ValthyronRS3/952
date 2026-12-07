package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public final class SanguineItemProbe { public static void main(String[] a)throws Exception{ Cache.initFlatReadOnly(Paths.get(a[0]));ItemDefinitions d=ItemDefinitions.getItemDefinitions(63964);System.out.println(d.getName()+" "+java.util.Arrays.toString(d.inventoryOptions));System.exit(0);}}
