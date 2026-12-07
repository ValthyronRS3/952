package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
public final class EquipmentHandEvidence {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        StringBuilder pins=new StringBuilder("# Paired950 Equipment Stats hand-component witnesses.\n");
        for(int id:new int[]{1205,45528,45529,841,9185,25891,9144,9245,25648,25660,1381,55540,55542,55490}) {
            ItemDefinitions d=Native950CacheItems.definition(id);
            System.out.println(id+"\t"+d.name+"\twear="+d.getEquipSlot()+"\tparams="+d.clientScriptData);
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>8,id&255);
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            pins.append("19.").append(id>>8).append('.').append(id&255).append('=').append(hash).append('\n');
        }
        if(args.length>1)Files.write(Paths.get(args[1]),pins.toString().getBytes(StandardCharsets.UTF_8));
        System.exit(0);
    }
}
