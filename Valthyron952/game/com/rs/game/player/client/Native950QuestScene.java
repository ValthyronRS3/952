package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * A narrated scene (ROUTERS P2-21): the player cannot walk or act, but dialogue stays alive.
 *
 * <p>{@code player.lock()} is the wrong tool for a narrated cutscene: {@code Native950Interactions} cancels
 * every conversation of a locked player each tick and refuses its dialogue input. While a scene is active the
 * router refuses:
 * <ul>
 *   <li>walking ({@code Native950Session.route});</li>
 *   <li>world clicks: objects, NPCs, ground items and item-on-X ({@code Native950Interactions.handle});</li>
 *   <li>every interface button and every player option ({@code Native950Interactions.handle}): lodestones,
 *       spellbook teleports, abilities, the ribbon - including its Exit/Logout buttons, so a player cannot log out
 *       through the UI until the scene ends, at most {@link #MAX_TICKS} ticks (closing the client still logs out,
 *       and logout ends the scene). Only the completion scroll and the quest modules' own {@code handleButton}
 *       answer;</li>
 *   <li>backpack and worn item options;</li>
 *   <li>a walk-then-interact clicked before the scene began: the router drops its pending object, NPC,
 *       item-on-object, item-on-NPC, ground-item, banker and bank-booth approaches on its next tick instead of
 *       walking on and dispatching them.</li>
 * </ul>
 * The dialogue path is untouched. {@link #begin} also stops the player where they stand: walking, a 910 route
 * event, the current skilling action, a fire being lit, and the player's combat (retired like a teleport does,
 * {@code Native950MeleeCombat.stop}). A scene always ends: {@link #end}, its tick bound, logout, or death.
 *
 * <p>No camera packet is verified on this revision (ROUTERS 17): scenes are narrated with the transcript's own
 * lines, NPC ForceTalk/animations and timed steps ({@code WorldTasksManager}), marked APPROXIMATED.
 */
final class Native950QuestScene {
    private static final Object KEY = new Object();
    /** A scene can never outlive this bound (60 s) even if its owner forgets to end it. */
    static final int MAX_TICKS = 100;
    private Native950QuestScene() { }

    /** Starts (or extends) a scene for at most {@code ticks} world ticks; stops the player where they stand. */
    static void begin(Player p, int ticks) {
        if (p == null) return;
        p.resetWalkSteps(); p.setRouteEvent(null);
        if (p.getActionManager() != null) p.getActionManager().forceStop();
        Native950Firemaking.cancelPending(p);
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.getTemporaryAttributtes().put(KEY, Native950QuestNpcs.tick() + Math.max(1, Math.min(ticks, MAX_TICKS)));
    }
    static void end(Player p) { if (p != null && p.getTemporaryAttributtes() != null) p.getTemporaryAttributtes().remove(KEY); }
    /** True while a scene holds this player. */
    static boolean active(Player p) {
        if (p == null || p.getTemporaryAttributtes() == null) return false;
        Object until = p.getTemporaryAttributtes().get(KEY);
        if (!(until instanceof Long)) return false;
        if (Native950QuestNpcs.tick() >= (Long) until) { p.getTemporaryAttributtes().remove(KEY); return false; }
        return true;
    }
}
