package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Full paired-cache GE identity audit and arithmetic/transfer regression acceptance. */
public final class Native950GrandExchangeCatalogAcceptance {
    private static int checks;
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if (args.length > 1) { writePins(Paths.get(args[1])); return; }
        Native950GrandExchangeCatalog.verify();
        int nativeBases = 0, noted = 0, shards = 0, limitCache = 0, longPrices = 0;
        for (int id = 0; id <= (Cache.STORE.getIndexes()[19].getLastArchiveId() << 8 | 255); id++) {
            ItemDefinitions d = Native950CacheItems.definition(id);
            if (!Native950GrandExchangeCatalog.nativeBase(d)) continue;
            nativeBases++;
            Native950GrandExchangeCatalog.Entry e = Native950GrandExchangeCatalog.entry(id);
            require(e != null && e.baseId == id, "Native market item missing " + id);
            require(Native950GuidePrices.rows().containsKey(id), "Paired native market item has no pinned wiki row " + id);
            if (d.shardTemplateId != -1) shards++;
            if (d.unknownInt69 > 0) limitCache++;
            if (e.guidePrice > Integer.MAX_VALUE) longPrices++;
            require(e.buyLimit > 0 && e.guidePrice > 0, "Missing guide or limit " + id);
            require(Native950GrandExchangeCatalog.canonical(new Item(id,1)) == id, "Ordinary market item rejected " + id);
            if (e.noteId != -1) {
                noted++;
                require(Native950GrandExchangeCatalog.entry(e.noteId) == e, "Note does not share base identity " + id);
                require(Native950GrandExchangeCatalog.canonical(new Item(e.noteId,37)) == id, "Noted stack rejected " + id);
                require(Native950GrandExchangeCatalog.collectionId(id,true) == e.noteId, "Noted collection changed item " + id);
                require(Native950GrandExchangeCatalog.limitKey(e.noteId) == e.limitKey, "Note evades buy limit " + id);
            }
        }
        require(nativeBases == 7323 && nativeBases == Native950GuidePrices.size(), "Paired native/wiki set drift");
        require(shards == 90 && limitCache == 4726 && longPrices == 24, "Native market audit counts changed");
        for (int id : new int[]{-1,995,54830,12158,29494,799,13444,36393,Native950ItemCatalog.MAX_ITEM_ID})
            require(Native950GrandExchangeCatalog.entry(id) == null, "Non-market/certificate-template/currency accepted " + id);
        require(Native950GrandExchangeCatalog.canonical(new Item(1511,2)) == -1, "Malformed unstackable slot accepted");
        require(Native950GrandExchangeCatalog.canonical(new Item(1511,1,7)) == -1, "Instance state discarded");
        require(Native950GrandExchangeCatalog.canonical(new Item(1512,100)) == 1511, "Logs certificate rejected");
        require(Native950GrandExchangeCatalog.entry(10033) != null, "Chinchompa Release option incorrectly forbids GE");
        require(Native950GrandExchangeCatalog.entry(7771) != null, "Clockwork cat special Drop incorrectly forbids GE");
        require(Native950GrandExchangeCatalog.entry(30054) != null, "Inherited LootShare market flag missing");
        require(Native950GrandExchangeCatalog.entry(1038).guidePrice > Integer.MAX_VALUE, "Partyhat long price truncated");
        require(Native950GrandExchangeCatalog.purchaseCollectionId(29492,false) == 29494, "Bought bond remains tradeable");
        require(Native950GrandExchangeCatalog.collectionId(29492,true) == 29492, "Unsold bond refund transformed");
        require(Native950GrandExchangeCatalog.tax(29492,133304107L,5) == 0, "RS3 bond taxed");
        require(Native950GrandExchangeCatalog.tax(1511,49,100) == 0, "Tax rounded after whole-stack multiplication");
        require(Native950GrandExchangeCatalog.tax(1511,50,7) == 7, "50-coin boundary wrong");
        require(Native950GrandExchangeCatalog.tax(1511,4992,3) == 297, "Wiki per-item rounding example wrong");
        require(Native950GrandExchangeCatalog.tax(1038,10000000000L,1) == 200000000L, "Wrong OSRS tax cap imported");
        require(Native950GrandExchangeCatalog.total(214000000000L,2) == 428000000000L, "Rare total overflow");
        require(Native950GrandExchangeCatalog.total(Native950GrandExchangeCatalog.MAX_MONEY,1) == Native950GrandExchangeCatalog.MAX_MONEY, "Retail long maximum refused");
        rejected(() -> Native950GrandExchangeCatalog.total(Long.MAX_VALUE,2));
        rejected(() -> Native950GrandExchangeCatalog.total(Native950GrandExchangeCatalog.MAX_MONEY,5));
        rejected(() -> Native950GrandExchangeCatalog.total(-1,1));
        rejected(() -> Native950GrandExchangeCatalog.total(1,-1));
        require(Native950GrandExchangeCatalog.slots(true) == 8 && Native950GrandExchangeCatalog.slots(false) == 3, "Membership slots wrong");
        System.out.println("GE catalog PASS: " + checks + " checks, " + nativeBases + " native market identities, " + noted
                + " reciprocal notes, " + shards + " inherited shard flags, " + limitCache + " native buy limits, "
                + longPrices + " prices above signed-int; instance state, currency, bond transform, per-item RS3 tax and overflow.");
    }
    private static void writePins(Path output) throws Exception {
        Set<Integer> ids = new TreeSet<Integer>();
        for (Native950GuidePrices.Row row : Native950GuidePrices.rows().values()) {
            Native950GrandExchangeCatalog.Entry e = Native950GrandExchangeCatalog.entry(row.id);
            require(e != null, "Wiki GE row rejected by native search predicate " + row.id);
            dependencies(row.id, ids);
            if (e.noteId >= 0) dependencies(e.noteId,ids);
            if (e.purchaseId != e.baseId) dependencies(e.purchaseId,ids);
        }
        dependencies(799,ids);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        List<String> out = new ArrayList<String>();
        out.add("# Native950 GE market definitions, reciprocal notes and template dependencies: id SHA256");
        for (int id : ids) out.add(id + "\t" + Native950TradeEligibility.hex(digest.digest(Cache.STORE.getIndexes()[19].getFile(id >>> 8,id & 255))));
        Files.write(output,out,StandardCharsets.UTF_8);
        System.out.println("GE catalog wrote " + ids.size() + " strict paired-cache pins to " + output);
    }
    private static void dependencies(int id, Set<Integer> ids) {
        if (id < 0 || !ids.add(id)) return;
        ItemDefinitions d = Native950CacheItems.definition(id);
        require(d != null,"Missing dependency " + id);
        if (d.certTemplateId >= 0) { dependencies(d.certTemplateId,ids); dependencies(d.certId,ids); }
        if (d.shardTemplateId >= 0) { dependencies(d.shardTemplateId,ids); dependencies(d.shardId,ids); }
    }
    private static void rejected(Runnable test) { try { test.run(); } catch (IllegalArgumentException | ArithmeticException expected) { checks++; return; } throw new AssertionError("Unsafe monetary value accepted"); }
    private static void require(boolean condition,String error) { checks++; if(!condition)throw new AssertionError(error); }
}
