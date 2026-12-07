package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/** SKILLS11 slayer: every 950 NPC definition carrying a Slayer family (param 50): id, name, level, family, Attack. */
public final class SlayerFamilySweepProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int archives = Cache.STORE.getIndexes()[18].getLastArchiveId() + 1;
        for (int id = 0; id < archives * 128; id++) {
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127); } catch (RuntimeException e) { continue; }
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException e) { continue; }
            Object p50 = d.clientScriptData == null ? null : d.clientScriptData.get(50);
            if (p50 == null) continue;
            System.out.println("FAM\t" + id + "\t" + d.name + "\t" + d.combatLevel + "\t" + p50 + "\t" + d.hasOption("Attack"));
        }
    }
}
