package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/** SKILLS11P2 slayer: print name, level, menu options, size and param 50 of the given NPC ids (args after the cache). */
public final class SlayerNpcOptionsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println(id + "\t<none>"); continue; }
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + "\t" + d.name + "\tlvl=" + d.combatLevel + "\tsize=" + d.size + "\topts=" + java.util.Arrays.toString(d.menuOptions)
                    + "\tp50=" + (d.clientScriptData == null ? null : d.clientScriptData.get(50)) + "\ttransform=" + (d.transformTo == null ? null : java.util.Arrays.toString(d.transformTo)));
        }
    }
}
