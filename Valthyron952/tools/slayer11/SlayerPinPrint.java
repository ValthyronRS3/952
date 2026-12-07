package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;

/** SKILLS11 slayer: prints npc.<id>=<SHA-256 of the raw index-18 definition> for each id (append-only pin lines). */
public final class SlayerPinPrint {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String kind = a[1];
        for (int i = 2; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            int index = "item".equals(kind) ? 19 : 18, shift = index == 18 ? 7 : 8;
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            System.out.println("PIN\t" + kind + "." + id + "=" + (raw == null ? "MISSING" : Native950NativeCombatRows.hash(raw)));
        }
    }
}
