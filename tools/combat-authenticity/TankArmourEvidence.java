package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
public final class TankArmourEvidence {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        StringBuilder pins=new StringBuilder("# Paired950 armour classification, tier and exclusion witnesses.\n");
        for(int id:new int[]{1155,1117,1075,1127,11832,4720,20159,22482,28608,1129,10551,2412,1173,
                26322,26325,35159,35161,35163,35165,35167,35174,35176,35178,35180,35182,
                35189,35191,35193,35195,35197,52260,52264,52268,52272,52278,37064,55424,55426,
                55466,55468,25001,36160,36161,36162,11235,883}) {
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
