package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.VarBitDefinitions;import java.nio.file.*;
/** SKILLS11P2 construction: varbit -> base varp and bit range. Read-only. */
public final class VarbitProbe { public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int i=1;i<a.length;i++){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(Integer.parseInt(a[i]));System.out.println(a[i]+" -> varp "+(d==null?null:d.baseVar+" bits "+d.startBit+".."+d.endBit));}System.exit(0);} }
