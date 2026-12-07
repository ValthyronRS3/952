package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.hunter.FlyingEntityHunter.FlyingEntities;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * Impling identity pins (current cache) and the jar "Loot" entry point. SKILLS11P2 hunter: the 910 FlyingEntities loot
 * buckets (60/30/9.8/0.2 tiers, jar-break cut) are gone - every impling jar, ordinary and rare, now loots from the wiki
 * jar pages via {@link Native950HunterRareImplings} ({@code hunter-implings-950.tsv} / {@code hunter-rare-implings-950.tsv}).
 * FlyingEntities is still used for the NPC/jar identities it pins here.
 */
public final class Native950Implings {
    public static final int EMPTY_JAR = 11260;
    private static final Properties PINS = load();
    private static final Map<String,Boolean> VERIFIED = new HashMap<>();
    private static Object store;
    private Native950Implings() { }

    static synchronized boolean pin(String kind,int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store=Cache.STORE; VERIFIED.clear(); }
        String key=kind+"."+id;
        if (VERIFIED.containsKey(key)) return VERIFIED.get(key);
        boolean matches=false;
        try {
            int index=kind.equals("npc")?18:kind.equals("item")?19:20, shift=index==19?8:7;
            byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
            if (raw!=null && PINS.containsKey(key)) {
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x",b&255));
                matches=PINS.getProperty(key).equals(hash.toString());
            }
        } catch (Exception invalid) { matches=false; }
        VERIFIED.put(key,matches);return matches;
    }
    static boolean item(int id) { return pin("item",id) && Native950CacheItems.entry(id)!=null; }
    public static boolean supports(FlyingEntities data) {
        if(data==null || !data.isImpling() || !pin("npc",data.getNpcId()) || !pin("sequence",6606)
                || !item(EMPTY_JAR) || !item(data.getReward()) || !item(10010) || !item(11259)) return false;
        Native950ItemCatalog.Entry jar=Native950CacheItems.entry(data.getReward());
        return jar!=null && "Loot".equalsIgnoreCase(jar.option(3));
    }
    public static boolean verifyCacheBindings() {
        for(String key:PINS.stringPropertyNames()) {
            String[] parts=key.split("\\.");
            if(parts.length==2 && (parts[0].equals("item") || parts[0].equals("npc") || parts[0].equals("sequence")))
                if(!pin(parts[0],Integer.parseInt(parts[1]))) return false;
        }
        for(FlyingEntities data:FlyingEntities.values()) if(data.isImpling()) {
            if(!supports(data))return false;
            for(Item[] bucket:buckets(data)) if(bucket!=null) for(Item reward:bucket) if(!item(reward.getId()) || reward.getAmount()<1)return false;
        }
        return true;
    }
    static Item[][] buckets(FlyingEntities data) {
        return new Item[][]{data.getRarleyCommon(),data.getCommon(),data.getRare(),data.getExtremelyRare()};
    }
    public static boolean isJar(int id) { return supports(FlyingEntities.forId(id)) || Native950HunterRareImplings.isJar(id); } // SKILLS11 hunter: rare implings
    public static boolean loot(Player player,int slot,int id,int option) {
        return loot(player,slot,id,option,bound->ThreadLocalRandom.current().nextInt(bound));
    }
    static boolean loot(Player player,int slot,int id,int option,IntUnaryOperator rolls) {
        // SKILLS11P2 hunter: every impling jar loots from its wiki jar page (the 910 bucket path was removed).
        return Native950HunterRareImplings.isJar(id) && Native950HunterRareImplings.loot(player,slot,id,option,rolls);
    }
    private static Properties load() {
        Properties p=new Properties();
        try(InputStream input=Native950Implings.class.getResourceAsStream("/native950/impling-assets-950.properties")) {
            if(input==null)throw new IllegalStateException("Missing950 impling pins");p.load(input);
            if(!"950".equals(p.getProperty("revision")))throw new IllegalStateException("Wrong impling revision");
            return p;
        } catch(java.io.IOException failure) {throw new IllegalStateException(failure);}
    }
}
