package com.rs.game.player.client;

import com.rs.cache.Cache;


/** Read-only: the standard-book teleport structs and names (which one is Ardougne Teleport, is it quest-gated). */
public final class PlagueCityTeleportProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(java.nio.file.Paths.get(args[0]));
        for (Native950Magic.Spell s : Native950Magic.teleports())
            System.out.println("SPELL " + s.struct + " " + s.name + " level " + s.level + " questGated " + Native950MagicTeleports.questGated(s.struct));
    }
}
