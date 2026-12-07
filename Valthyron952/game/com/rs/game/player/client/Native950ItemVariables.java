package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Proven domain5 item variables read by native tooltip5828. Unknown legacy NIS state is never forwarded. */
public final class Native950ItemVariables {
    private static final int[] EMPTY = new int[0];
    private static Object store;
    private static final Map<Integer,Integer> FLETCHING = new HashMap<>(), TAILORING = new HashMap<>(), SMITHING = new HashMap<>();
    private Native950ItemVariables() { }

    static boolean supports(int id) {
        return id==Native950GraceOfTheElves.WORN || Native950RunePouches.filled(id) || Native950CraftingLongProjects.supports(id) || Native950DivinationHallTooltip.supports(id) || Native950MasterworkBowProjects.supports(id) || Native950CraftingBowProjects.supports(id) || Native950GatheringItemVariables.supports(id) || Native950InventionItemVariables.supports(id) || id==24205 || Native950TravelItemVariables.supports(id) || Native950SafecrackingGuild.bagId(id) || id == Native950SmithingUnfinished.ID || id == Native950SmithingMasterwork.PARTIALLY_FOLDED
                || id == Native950FletchingUnfinished.ID || id >= 59002 && id <= 59012
                || id >= 59090 && id <= 59095 || id >= 60544 && id <= 60550 || id >= 60596 && id <= 60602;
    }
    /** Only the player's own inventory/bank/equipment publisher supplies an owner; previews remain context-free. */
    static int[] of(com.rs.game.player.Player owner, Item item) {
        if(owner!=null&&item!=null&&Native950DivinationHallTooltip.supports(item.getId()))return Native950DivinationHallTooltip.variables(owner,item);
        if(owner!=null&&item!=null&&item.getId()==Native950CraftingGemBags.REGULAR)return Native950CraftingGemTooltip.variables(owner,item);
        if(owner!=null&&item!=null&&Native950GatheringItemVariables.supports(item.getId()))return Native950GatheringItemVariables.of(owner,item);
        return of(item);
    }
    static int[][] rows(com.rs.game.player.Player owner, Item[] items) {
        int[][] rows=new int[items.length][];for(int i=0;i<rows.length;i++)rows[i]=of(owner,items[i]);return rows;
    }
    static int[][] rows(Item[] items) {
        int[][] rows = new int[items.length][];
        for (int i = 0; i < items.length; i++) rows[i] = of(items[i]);
        return rows;
    }
    static int[] of(Item item) {
        // The common container path must remain cache-independent for ordinary items and test fixtures.
        if (item == null || item.getAmount() != 1 || !supports(item.getId()) || Cache.STORE == null || !Cache.isFlatReadOnly()) return EMPTY;
        if(item.getId()==Native950GraceOfTheElves.WORN)return Native950GraceOfTheElves.variables(item);
        if(Native950RunePouches.filled(item.getId()))return Native950RunePouchTooltip.of(item);
        if(Native950CraftingLongProjects.supports(item.getId()))return Native950CraftingLongProjects.variables(item);
        if(Native950DivinationHallTooltip.supports(item.getId()))return EMPTY;
        if(Native950GatheringItemVariables.supports(item.getId()))return Native950GatheringItemVariables.of(item);
        if(Native950MasterworkBowProjects.supports(item.getId()))return Native950MasterworkBowProjects.variables(item);
        if(Native950CraftingBowProjects.supports(item.getId()))return Native950CraftingBowProjects.variables(item);
        if(item.getId()==24205)return Native950RunecraftingPouchTooltip.of(item);
        if(Native950TravelItemVariables.supports(item.getId()))return Native950TravelItemVariables.of(item);
        if(Native950InventionItemVariables.supports(item.getId()))return Native950InventionItemVariables.of(item);
        verifyCacheBindings();
        if (Native950SafecrackingGuild.bagId(item.getId())) return Native950SafecrackingGuild.variables(item);
        if (item.getId() == Native950SmithingMasterwork.PARTIALLY_FOLDED) {
            int folds = Native950SmithingMasterwork.counter(item);
            return folds > 0 && folds < Native950SmithingMasterwork.FOLDS ? new int[] {1, folds} : EMPTY;
        }
        if (item.getId() == Native950SmithingUnfinished.ID) {
            if (!Native950SmithingUnfinished.marked(item)) return EMPTY;
            Native950SmithingAssets.Row row = Native950Smithing.row(Native950SmithingUnfinished.product(item));
            if (row == null) return EMPTY;
            int progress = Native950SmithingUnfinished.progress(item), heat = Native950SmithingUnfinished.heat(item);
            Integer key = SMITHING.get(row.id);
            if (key == null || progress > row.progress || progress > 65535 || heat > Native950SmithingProject.MAX_HEAT) return EMPTY;
            // Intrinsic project XP, including the complete burial set's5%; personal bonus XP remains external.
            long pool = Math.round(row.xp * (row.set ? 1.05 : 1.0) * 10);
            long remaining = pool - pool * progress / row.progress;
            if (remaining < 0 || remaining > Integer.MAX_VALUE) return EMPTY;
            return new int[] {1, key | (progress << 16), 2, (int)remaining, 3, heat};
        }
        if (item.getId() == Native950FletchingUnfinished.ID) {
            Native950FletchingProjects.Row row = Native950FletchingProjects.row(Native950FletchingUnfinished.product(item));
            if (row == null) return EMPTY;
            int progress = Native950FletchingUnfinished.progress(item);
            Integer key = FLETCHING.get(row.product);
            if (key == null || progress < 0 || progress > row.progress) return EMPTY;
            return new int[] {1, key | (progress << 16), 2, remaining(row.xp, progress, row.progress)};
        }
        Native950Tailoring.Product product = Native950Tailoring.product(item);
        if (product == null) return EMPTY;
        int id = item.getId(), progress = Native950Tailoring.progress(item), miscuts = Native950Tailoring.miscuts(item);
        boolean damaged = product.adornment ? id == Native950Tailoring.DAMAGED_ADORNMENT
                : id == Native950Tailoring.DAMAGED_DRAFT || id == Native950Tailoring.DAMAGED_ARMOUR;
        Integer key = TAILORING.get(product.id);
        if (key == null || progress > product.progress || (id != product.draft && id != product.unfinished && !damaged)) return EMPTY;
        return new int[] {1, key | (progress << 16), 2, remaining(product.xp, progress, product.progress), 3, miscuts};
    }
    private static int remaining(double xp, int progress, int target) {
        return (int)Math.max(0, Math.min(Integer.MAX_VALUE, Math.round(xp * 10 * (target - progress) / target)));
    }
    public static synchronized void verifyCacheBindings() {
        if (store == Cache.STORE) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Native item variables need the 950 cache");
        Properties pins = new Properties();
        try (InputStream in = Native950ItemVariables.class.getResourceAsStream("/native950/production-item-variables-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing native item-variable pins");
            pins.load(in);
            for (String name : pins.stringPropertyNames()) {
                String[] parts = name.split("\\."); int id = Integer.parseInt(parts[1]);
                byte[] raw = parts[0].equals("varbit") ? Cache.STORE.getIndexes()[2].getFile(69,id)
                        : parts[0].equals("enum") ? Cache.STORE.getIndexes()[17].getFile(id >>> 8,id & 255)
                        : Cache.STORE.getIndexes()[12].getFile(id,0);
                if (raw == null) throw new IllegalStateException("Missing " + name);
                StringBuilder hash = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x",b & 255));
                if (!hash.toString().equals(pins.getProperty(name))) throw new IllegalStateException("Changed native item-variable binding " + name);
            }
        } catch (java.io.IOException | java.security.NoSuchAlgorithmException invalid) { throw new IllegalStateException(invalid); }
        for (int[] row : new int[][] {{56966,1,0,15},{56967,1,16,31},{56968,2,0,30},
                {43222,1,0,15},{43223,1,16,31},{43224,2,0,30},{43225,3,0,15},{43229,1,0,9},
                {58104,1,0,15},{58105,1,16,31},{58106,2,0,30},{58107,3,0,3}}) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if (d.varDomain != 5 || d.baseVar != row[1] || d.startBit != row[2] || d.endBit != row[3])
                throw new IllegalStateException("Changed native item-variable slice " + row[0]);
        }
        reverse(6535,FLETCHING); reverse(8465,TAILORING);
        SMITHING.clear();
        for (Map.Entry<Long,Object> entry : RS3ClientScriptMap.getMap(15095).getValues().entrySet()) {
            if (!(entry.getValue() instanceof Integer) || entry.getKey() < 1 || entry.getKey() > 65535)
                throw new IllegalStateException("Invalid Smithing project enum");
            // Two newer native products have equivalent enum aliases; choose the lowest actual key deterministically.
            SMITHING.merge((Integer)entry.getValue(),entry.getKey().intValue(),Math::min);
        }
        store = Cache.STORE;
    }
    private static void reverse(int enumId, Map<Integer,Integer> target) {
        target.clear();
        for (Map.Entry<Long,Object> entry : RS3ClientScriptMap.getMap(enumId).getValues().entrySet()) {
            if (!(entry.getValue() instanceof Integer) || entry.getKey() < 1 || entry.getKey() > 65535
                    || target.put((Integer)entry.getValue(),entry.getKey().intValue()) != null)
                throw new IllegalStateException("Invalid native project enum " + enumId);
        }
    }
}
