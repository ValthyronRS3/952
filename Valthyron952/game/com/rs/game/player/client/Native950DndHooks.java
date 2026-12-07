package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * BIG8P2 "dnd": the public entry points shared engine classes call into the (package-private) D&amp;D modules.
 * Every hook is isolated: a failure is logged once and never reaches the caller.
 */
public final class Native950DndHooks {
    private static volatile boolean warned;
    private Native950DndHooks() { }

    /** Skills.addXp (native branch): skilling XP fills effigies (Effigy Incubator). */
    public static void xpGained(Player p, int skill, double xp) {
        try { Native950DndEffigy.gained(p, skill, xp); }
        catch (RuntimeException failure) { if (!warned) { warned = true; System.out.println("[dnd] effigy hook failed: " + failure); } }
    }

    /** Native950Divination.ConvertJourney.convert: one memory converted at a rift (the Guthixian Cache rift counter). */
    public static void memoryConverted(Player p, com.rs.game.WorldObject rift) {
        try { Native950DndGuthixianCache.converted(p, rift); }
        catch (RuntimeException failure) { if (!warned) { warned = true; System.out.println("[dnd] cache rift hook failed: " + failure); } }
    }
}
