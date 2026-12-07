package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream r6-deathrules audit probe (read-only). For every row of the wiki kept_on_death table it asks what
 * the round-6 vitals production policy (local exclusions: cache value &lt; 1, noted/lent/bound/shard,
 * destroy option, param 31, legacy ItemConstants.keptOnDeath) does with the item, and how the cache value
 * compares with the wiki guide price. Usage: DeathRulesAuditProbe &lt;950-flat-cache&gt;
 */
public final class DeathRulesAuditProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Map<String, Integer> counts = new TreeMap<>();
        int priced = 0, pricedDiffers = 0, pricedOverInt = 0, examples = 0;
        for (Native950KeptOnDeath.Row row : Native950KeptOnDeath.table().values()) {
            Native950KeptOnDeath.Rule rule = Native950KeptOnDeath.rule(row.id);
            if (rule == null) { counts.merge("renamed", 1, Integer::sum); continue; }
            ItemDefinitions d = Native950CacheItems.definition(row.id);
            String local;
            if (d == null || !d.loaded) local = "noDefinition";
            else if (d.certTemplateId != -1) local = "noted";
            else if (d.lendTemplateId != -1) local = "lent";
            else if (d.bindTemplateId != -1) local = "bound";
            else if (d.shardTemplateId != -1) local = "shard";
            else if (d.isDestroyItem()) local = "destroyOption";
            else if (d.getCSOpcode(31, 0) != 0) local = "param31";
            else if (d.getValue() < 1) local = "cacheValue0";
            else {
                boolean legacyKept;
                try { legacyKept = com.rs.game.player.content.ItemConstants.keptOnDeath(new Item(row.id, 1)); }
                catch (RuntimeException failure) { legacyKept = true; }
                local = legacyKept ? "legacyKept" : "candidate";
            }
            counts.merge(rule.wiki + "/" + local, 1, Integer::sum);
            long price = Native950GuidePrices.price(row.id);
            if (price > 0) {
                priced++;
                if (d != null && price != d.getValue()) pricedDiffers++;
                if (price > Integer.MAX_VALUE) pricedOverInt++;
            }
            if (rule == Native950KeptOnDeath.Rule.RECLAIMABLE && !"candidate".equals(local) && examples < 25) {
                examples++;
                System.out.println("example reclaimable-but-locally-kept\t" + row.id + "\t" + row.name + "\t" + local
                        + "\tcacheValue=" + (d == null ? -1 : d.getValue()) + "\tguide=" + price);
            }
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) System.out.println(e.getKey() + "\t" + e.getValue());
        System.out.println("tableRowsWithGuidePrice=" + priced + " guideDiffersFromCacheValue=" + pricedDiffers
                + " guideOverInt=" + pricedOverInt + " guideRows=" + Native950GuidePrices.size());
        for (int id : new int[] {1127, 1079, 1163, 1185, 4151, 4753, 29854, 1265, 590, 560, 1038, 962})
            System.out.println("sample\t" + id + "\t" + Native950CacheItems.definition(id).getName() + "\trule=" + Native950KeptOnDeath.rule(id)
                    + "\tcacheValue=" + Native950CacheItems.definition(id).getValue() + "\tguide=" + Native950GuidePrices.price(id));
        // Noted ids: are they in the table, and what does the unnoted row say?
        int noted = 0, notedWithUnnotedRule = 0;
        for (int id = 0; id < 60000; id++) {
            ItemDefinitions d;
            try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { continue; }
            if (d == null || !d.loaded || d.certTemplateId == -1) continue;
            noted++;
            if (Native950KeptOnDeath.rule(d.certId) != null) notedWithUnnotedRule++;
        }
        System.out.println("notedIds=" + noted + " notedWhoseUnnotedHasWikiRule=" + notedWithUnnotedRule);
    }
}
