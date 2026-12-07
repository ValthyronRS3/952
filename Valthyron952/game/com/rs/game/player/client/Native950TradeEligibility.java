package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Audited current-cache ordinary transfers; special transfer transformations remain unsupported. */
public final class Native950TradeEligibility {
    private Native950TradeEligibility() { }
    private static Object verified;
    private static final class Pins {
        static final Map<Integer,Row> ITEMS=load();
    }
    private static final class Row {
        final int base;final String hash;
        Row(int base,String hash){this.base=base;this.hash=hash;}
    }
    public static boolean eligible(Item item) {
        if(item==null||item.getAmount()<1||!Native950ItemState.supported(item)
                ||!Native950ItemState.capture(item).isEmpty())return false;
        verify();
        Row row=Pins.ITEMS.get(item.getId());
        if(row==null||row.base<0||canonical(item.getId())!=row.base)return false;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d.stackable==1||item.getAmount()==1;
    }
    /** Also used by the reproducible audit; has no dependency on its generated manifest. */
    static int canonical(int id) {
        ItemDefinitions d=Native950CacheItems.definition(id);
        if(!shape(d)||Native950DaemonheimResources.isDungeonItem(id))return -1;
        if(d.certTemplateId==-1)return base(d)?id:-1;
        // Only the actual reciprocal bank certificate, never an adjacent-ID guess or a template chain.
        if(d.certTemplateId!=799||!d.noted||d.stackable!=1)return -1;
        ItemDefinitions b=Native950CacheItems.definition(d.certId);
        return base(b)&&b.certId==id&&b.name.equals(d.name)&&!Native950DaemonheimResources.isDungeonItem(b.getId())?b.getId():-1;
    }
    private static boolean shape(ItemDefinitions d) {
        return d!=null&&d.name!=null&&!d.name.trim().isEmpty()&&!"null".equalsIgnoreCase(d.name)
                &&d.lendTemplateId==-1&&!d.lended&&d.bindTemplateId==-1&&d.shardTemplateId==-1
                &&(d.stackable==0||d.stackable==1);
    }
    private static boolean base(ItemDefinitions d) {
        if(!shape(d)||d.noted||d.certTemplateId!=-1)return false;
        // A conservative ordinary-transfer boundary. These markers are excluded, not relabelled
        // as universal tradeability flags: e.g.31 also occurs on release/quest/special-disposal items.
        for(int key:new int[]{31,59,1047,3757,3758,3759})
            if(d.clientScriptData!=null&&d.clientScriptData.containsKey(key)) {
                Object value=d.clientScriptData.get(key);
                if(!(value instanceof Integer)||((Integer)value).intValue()!=0)return false;
            }
        if(d.inventoryOptions==null||d.inventoryOptions.length<5||!"drop".equalsIgnoreCase(d.inventoryOptions[4]))return false;
        // Legacy's misleading field name `unnoted` is the raw opcode65 flag, not d.noted.
        // Coins are the existing separately pinned currency exception to that positive flag.
        return d.unnoted||(d.getId()==995&&"Coins".equals(d.name)&&d.stackable==1&&d.certId==-1);
    }
    public static synchronized void verify() {
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Trade eligibility requires the selected paired cache");
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            for(Map.Entry<Integer,Row> entry:Pins.ITEMS.entrySet()) {
                int id=entry.getKey();Row row=entry.getValue();
                byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
                if(raw==null||!hex(digest.digest(raw)).equals(row.hash))throw new IOException("Trade definition drift "+id);
                if(row.base>=0&&canonical(id)!=row.base)throw new IOException("Trade policy drift "+id);
            }
        }catch(Exception failure){throw new IllegalStateException("Current trade eligibility verification failed",failure);}
        verified=Cache.STORE;
    }
    static String hex(byte[] bytes){char[] out=new char[bytes.length*2];String digits="0123456789abcdef";for(int i=0;i<bytes.length;i++){out[i*2]=digits.charAt((bytes[i]>>>4)&15);out[i*2+1]=digits.charAt(bytes[i]&15);}return new String(out);}
    private static Map<Integer,Row> load() {
        Map<Integer,Row> rows=new LinkedHashMap<>();
        try(InputStream stream=Native950TradeEligibility.class.getResourceAsStream("/native950/trade-eligibility-950.tsv")) {
            if(stream==null)throw new IOException("Missing trade eligibility pins");
            BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8));String line;
            while((line=reader.readLine())!=null)if(!line.isEmpty()&&!line.startsWith("#")) {
                String[] p=line.split("\t");int id=Integer.parseInt(p[0]);
                if(p.length!=3||id<0||id>Native950ItemCatalog.MAX_ITEM_ID||!p[2].matches("[0-9a-f]{64}")
                        ||rows.put(id,new Row(Integer.parseInt(p[1]),p[2]))!=null)throw new IOException("Malformed trade eligibility pin");
            }
            if(!rows.containsKey(995)||!rows.containsKey(799)||rows.size()<30)throw new IOException("Incomplete trade eligibility pins");
        }catch(IOException|RuntimeException failure){throw new IllegalStateException("Trade eligibility pins unavailable",failure);}
        return Collections.unmodifiableMap(rows);
    }
}
