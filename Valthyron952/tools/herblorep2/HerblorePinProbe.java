package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
/** Pass-2 dev tool: print pin lines for every identity of the admitted rows (plus extra kind.id args) missing from the pin file. */
public final class HerblorePinProbe {
    public static void main(String[] a)throws Exception{
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Properties pins=new Properties();
        try(java.io.InputStream in=HerblorePinProbe.class.getResourceAsStream("/native950/herblore-fourthpass-950.properties")){pins.load(in);}
        TreeSet<String> keys=new TreeSet<>();
        for(Native950HerbloreAssets.Row row:Native950HerbloreAssets.rows())keys.addAll(Native950HerbloreAssets.identities(row));
        for(int i=1;i<a.length;i++)keys.add(a[i]);
        for(String key:keys){if(pins.getProperty(key)!=null)continue;
            String kind=key.substring(0,key.indexOf('.'));int id=Integer.parseInt(key.substring(key.indexOf('.')+1));
            byte[] bytes=Cache.STORE.getIndexes()[Native950HerbloreAssets.index(kind)].getFile(id>>>Native950HerbloreAssets.shift(kind),id&((1<<Native950HerbloreAssets.shift(kind))-1));
            StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
            System.out.println(key+"="+hex);}
    }
}
