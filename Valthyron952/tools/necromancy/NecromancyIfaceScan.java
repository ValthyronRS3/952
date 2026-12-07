package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;

/** SKILLS11P2 necromancy: read-only scan of every interface for component texts naming ritual screens. */
public final class NecromancyIfaceScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]).toAbsolutePath().normalize());
        String[] needles = a[1].toLowerCase().split("[|]");
        int groups = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1;
        for (int g = 0; g < groups; g++) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(g); } catch (Throwable t) { continue; }
            if (comps == null) continue;
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null || c.text == null) continue;
                String t = c.text.toLowerCase();
                for (String n : needles) if (t.contains(n)) { System.out.println(g + ":" + i + " '" + c.text + "'"); break; }
            }
        }
        System.exit(0);
    }
}
