package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import java.util.Map;
import java.util.WeakHashMap;

/** Demon-only body overrides; wire derived from the 950 client, model IDs retained from 910. */
final class Native950BDemonFlashMobAppearance {
    private static final Map<NPC, Appearance> ACTIVE = new WeakHashMap<NPC, Appearance>();
    static boolean available() { return true; }
    static boolean symbolAvailable() { return false; }
    static void apply(NPC npc, int prefix, String name) {
        if (npc == null || (npc.getId() != 16731 && npc.getId() != 16732) || prefix < 0 || prefix > 3)
            throw new IllegalArgumentException("Demon appearance requires a Demon Flash Mob NPC and prefix 0..3");
        // Validate before storing; names cannot corrupt a following update block.
        new Native950NpcMasks.Update().name(name);
        ACTIVE.put(npc, new Appearance(prefix, name, Native950BossClock.now()));
    }
    static boolean extraMasks(NPC npc, Native950NpcMasks.Update update, boolean added) {
        boolean glow = Native950DndHerbyWerby.glowMasks(npc, update, added);
        Appearance appearance = ACTIVE.get(npc);
        if (appearance == null || npc.hasFinished() || (npc.getId() != 16731 && npc.getId() != 16732)) return glow;
        if (!added && appearance.changedTick != Native950BossClock.now()
                && (update.mask() & Native950NpcMasks.MASK_TRANSFORM) == 0) return false;
        update.bodyModels(appearance.models).name(appearance.name);
        return true;
    }
    static void symbol(NPC npc) {
        throw new UnsupportedOperationException("The 950 warning symbol asset is not identified");
    }
    private static final class Appearance {
        final int[] models;
        final String name;
        final long changedTick;
        Appearance(int prefix, String name, long tick) {
            models = new int[]{83210 + prefix, 83215 + prefix, 83220 + prefix, 83225 + prefix};
            this.name = name;
            changedTick = tick;
        }
    }
    private Native950BDemonFlashMobAppearance() { }
}
