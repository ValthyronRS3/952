package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Read-only cache proof of Souls/Finality wearable identities, including negative broken/noted controls. */
public final class PrayerCombatEquipmentPins {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Integer> ids=new ArrayList<>(Arrays.asList(31875,31876,31877,35380,41963,41964,41965,50465,50466,50467,50468,50471,50472,50473));
        for(int id=51051;id<=51078;id++)ids.add(id);
        List<String> pins=new ArrayList<>();pins.add("# OpenRS2 2721 / revision950.1 prayer combat neckwear; includes broken/noted negative controls.");
        for(int id:ids){
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
            if(raw==null)throw new IllegalStateException("Missing item "+id);
            ItemDefinitions d=Native950CacheItems.definition(id);
            if(d.name==null||!d.name.contains("Amulet of souls")&&!d.name.contains("Essence of Finality"))throw new IllegalStateException("Unexpected item "+id+" "+d.name);
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            pins.add("19."+(id>>>8)+"."+(id&255)+"="+hash);
            System.out.println(id+"\t"+d.name+"\tnote="+d.certTemplateId+"\twear="+d.getEquipSlot()+"\tparams="+d.clientScriptData);
        }
        Files.write(Paths.get(args[1]),pins,StandardCharsets.UTF_8);
        System.out.println("PASS Prayer combat equipment pins: "+ids.size()+" exact item definitions");System.exit(0);
    }
}
