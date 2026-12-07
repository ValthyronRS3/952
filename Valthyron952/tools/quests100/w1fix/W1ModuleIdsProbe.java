package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.Arrays;

/** w1fix: prints every registered quest module's claimed NPC/object/item ids and its spawns() rows (tooling only). */
public final class W1ModuleIdsProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (Native950QuestModule m : Native950QuestHooks.modules()) {
            String name = m.getClass().getSimpleName();
            System.out.println("MOD " + name + " npcs=" + Arrays.toString(m.npcIds()) + " objects=" + Arrays.toString(m.objectIds()) + " items=" + Arrays.toString(m.itemIds()));
            try { for (Native950QuestSpawns.Spawn s : m.spawns()) System.out.println("ROW " + name + " " + s.npcId + " " + s.tile.getX() + " " + s.tile.getY() + " " + s.tile.getPlane()); }
            catch (Throwable t) { System.out.println("ROWERR " + name + " " + t); }
        }
    }
}
