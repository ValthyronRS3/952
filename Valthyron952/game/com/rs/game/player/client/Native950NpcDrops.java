package com.rs.game.player.client;

import com.rs.cache.filestore.store.Store;
import com.rs.Settings;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.data.parsers.npcs.NPCDropsDataParser;
import com.rs.utils.data.parsers.npcs.NPCDropTableRolls;
import com.rs.utils.data.parsers.npcs.pojos.NPCDrop;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.security.MessageDigest;

/** Adapts the existing 910 ordinary drop table to items validated against the selected 950 cache. */
public final class Native950NpcDrops {
    private Native950NpcDrops() { }
    // Reuse Native950CacheContent.itemCatalog's established coin pin. Its old Convert menu
    // became Add to pouch; that menu change does not invalidate the currency used by loot.
    private static final String COINS_SHA256 = "628c2fd1154e10ed7eb2cda75f31d9736d12636269323e6adab292bbffac45ff";
    private static Store metadataStore;
    private static final Map<Integer, ItemMetadata> metadata = new HashMap<Integer, ItemMetadata>();
    static Native950DropTables.Rolls wikiRolls = Native950DropTables.LIVE; // BIG8P2 fix-inv: acceptances pin real kills' rolls

    /** Caller supplies the legacy damage-credit owner and owns placement/lifetime, as NPC.drop does. */
    public static List<Item> roll(NPC npc, Player owner) {
        if (npc == null || owner == null || !npc.isNative950() || !owner.isNative950()) return Collections.emptyList();
        if (Native950QDesertTreasure.ownsDrops(npc)) return Collections.emptyList(); // Exact owned quest actors deliver their verified quest rewards.
        // r6 drops: the harvested RS3 wiki table (Always, one main roll, tertiary groups) owns every identity it
        // binds, on its own SHA-256 pins; the 910 table remains only as a flagged fallback for the rest.
        Native950DropTables.Table wiki = Native950DropTables.table(npc.getId());
        List<Item> loot;
        if (wiki != null && Native950DropTables.pinnedNpc(npc.getId())) {
            loot = wikiRoll(wiki, wikiRolls); // BIG8P2 fix-inv: pinnable wiki-table roll (LIVE outside tests)
        } else {
            if (!Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, npc.getId())) return Collections.emptyList();
            noteFallback(npc.getId());
            loot = roll(NPCDropsDataParser.getDrops(npc.getId()), Settings.getDropQuantityRate(owner),
                    Settings.DOUBLE_DROPS, Native950NpcDrops::metadata, NPCDropTableRolls.LEGACY_ROLLS);
        }
        loot = Native950PofDrops.append(npc, owner, loot); // BIG8 pof: unchecked farm animals (eggs, rabbits, yaks) at the wiki rates
        // Summoning charms roll independently of the monster's own table; append without disturbing it.
        List<Item> charms = Native950SummoningCharms.roll(npc, owner);
        if (charms.isEmpty()) return loot;
        List<Item> combined = new ArrayList<Item>(loot);
        for (Item charm : charms) if (metadata(charm.getId()) != null) combined.add(charm);
        return Collections.unmodifiableList(combined);
    }

    /** One wiki-table kill; rows whose item fails the current cache metadata check are withheld, never replaced. */
    static List<Item> wikiRoll(Native950DropTables.Table table, Native950DropTables.Rolls random) {
        List<Item> out = new ArrayList<Item>();
        for (Item item : Native950DropTables.roll(table, random, Settings.DOUBLE_DROPS))
            if (metadata(item.getId()) != null) out.add(item);
        return Collections.unmodifiableList(out);
    }

    private static final java.util.Set<Integer> FALLBACK_NOTED = new java.util.HashSet<Integer>();
    /** The 910 table is a flagged fallback: say once per identity which creature still rolls it and why. */
    private static void noteFallback(int npcId) {
        synchronized (FALLBACK_NOTED) {
            if (!FALLBACK_NOTED.add(npcId)) return;
        }
        String reason = Native950DropTables.fallbackReason(npcId);
        System.out.println("[Native950Drops] NPC " + npcId + " rolls the 910 fallback table ("
                + (reason == null ? "not a placed attackable identity in the r6 harvest" : reason) + ")");
    }

    static List<Item> roll(NPCDrop[] table, double multiplier, boolean doubleDrops,
            IntFunction<ItemMetadata> items, NPCDropTableRolls.Rolls random) {
        List<Item> result = new ArrayList<Item>();
        // Contract reductions, donation conversions and unrelated death callbacks remain with those systems.
        NPCDropTableRolls.roll(table, multiplier, 100,
                drop -> validRow(drop, doubleDrops) && items.apply(drop.getItemId()) != null,
                drop -> {
                    int amount = NPCDropTableRolls.amount(drop, random);
                    if (doubleDrops) amount *= 2;
                    if (amount > 0) result.add(new Item(drop.getItemId(), amount));
                }, random);
        return Collections.unmodifiableList(result);
    }

    private static boolean validRow(NPCDrop drop, boolean doubleDrops) {
        return Double.isFinite(drop.getRate()) && drop.getRate() >= 0 && drop.getRate() <= 100
                && drop.getMinAmount() >= 0 && drop.getMaxAmount() >= drop.getMinAmount()
                && drop.getMaxAmount() <= (doubleDrops ? Integer.MAX_VALUE / 2 : Integer.MAX_VALUE - 1);
    }

    /** Supplies current stack and note semantics for ground-item storage and pickup. */
    public static synchronized ItemMetadata metadata(int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Native950 drops require the selected read-only cache");
        if (metadataStore != Cache.STORE) { metadata.clear(); metadataStore = Cache.STORE; }
        if (!metadata.containsKey(id)) metadata.put(id, resolveMetadata(id,
                value -> Native950IdValidity.get().isSafe(Native950IdValidity.Kind.ITEM, value)
                        || Native950DropTables.pinnedItem(value),
                value -> Cache.STORE.getIndexes()[19].getFile(value >>> 8, value & 255)));
        return metadata.get(id);
    }

    static ItemMetadata resolveMetadata(int id, IntPredicate safe, IntFunction<byte[]> files) {
        if (id < 1 || id > 65534) return null;
        try {
            byte[] bytes = files.apply(id);
            if (!safe.test(id) && !pinnedCoins(id, bytes)) return null;
            ItemDefinitions definition = bytes == null ? null : ItemDefinitions.decodeStrict947(id, bytes, null);
            if (definition == null || transformed(definition)) return null;
            if (definition.certTemplateId == -1) {
                if (!named(definition)) return null;
                return new ItemMetadata(id, definition.getName(), definition.isStackable(), false, id);
            }
            int baseId = definition.getCertId();
            if (baseId < 1 || baseId > 65534 || baseId == id || !safe.test(baseId)) return null;
            ItemDefinitions base = decode(baseId, files);
            // A noted table row remains that exact id. Never invent baseId+1 or use a stale 910 certificate.
            if (base == null || !named(base) || transformed(base) || base.certTemplateId != -1
                    || base.getCertId() != id || decode(definition.certTemplateId, files) == null) return null;
            return new ItemMetadata(id, base.getName(), true, true, baseId);
        } catch (RuntimeException invalid) { return null; }
    }
    static boolean pinnedCoins(int id, byte[] bytes) {
        if (id != 995 || bytes == null) return false;
        try {
            StringBuilder hex = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes))
                hex.append(String.format("%02x", value & 255));
            return COINS_SHA256.equals(hex.toString());
        } catch (java.security.NoSuchAlgorithmException missing) { throw new IllegalStateException(missing); }
    }
    private static ItemDefinitions decode(int id, IntFunction<byte[]> files) {
        if (id < 0 || id > 0xffffff) return null;
        byte[] bytes = files.apply(id);
        return bytes == null ? null : ItemDefinitions.decodeStrict947(id, bytes, null);
    }
    private static boolean transformed(ItemDefinitions definition) {
        return definition.lendTemplateId != -1 || definition.bindTemplateId != -1 || definition.shardTemplateId != -1;
    }
    private static boolean named(ItemDefinitions definition) {
        return definition.getName() != null && !definition.getName().trim().isEmpty()
                && !"null".equalsIgnoreCase(definition.getName());
    }
    public static final class ItemMetadata {
        public final int id, baseId;
        public final String name;
        public final boolean stackable, noted;
        ItemMetadata(int id, String name, boolean stackable, boolean noted, int baseId) {
            this.id = id; this.name = name; this.stackable = stackable; this.noted = noted; this.baseId = baseId;
        }
    }
}
