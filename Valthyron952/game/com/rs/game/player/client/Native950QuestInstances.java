package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Quest instances (ROUTERS 16, P2-19): a thin wrapper over {@link Native950Instances}, the most complete
 * quest-ready subsystem, adding the two things quests need - a boss spawned with a quest combat profile, and a
 * per-instance callback for its ticks, its NPCs' deaths and its release. The instance itself keeps every rule
 * of {@link Native950Instances}: logout and saved-position safety, the sweep that releases a square the owner
 * left, guests.
 */
final class Native950QuestInstances {
    /** Per-instance callbacks; every one runs on the world thread and is isolated like a module hook. */
    interface Callbacks {
        /** Once per world tick while the instance is live. */
        default void tick(Native950Instances.Instance instance) { }
        /** An NPC this instance spawned died in native combat ({@code killer} = the credited player, may be null). */
        default void npcDied(Native950Instances.Instance instance, Player killer, NPC npc) { }
        /** The instance was released (the owner left, died out of it, logged out). */
        default void released(Native950Instances.Instance instance) { }
    }

    private static final Map<Native950Instances.Instance, Callbacks> LIVE = new IdentityHashMap<>();
    private Native950QuestInstances() { }

    /** Builds and enters {@code template} for {@code owner}; the callbacks follow the instance until it is released. */
    static Native950Instances.Instance enter(Player owner, Native950Instances.Template template, Callbacks callbacks) {
        Native950Instances.Instance instance = Native950Instances.enter(owner, template);
        if (instance != null && callbacks != null) LIVE.put(instance, callbacks);
        return instance;
    }
    /** Walks the player back out (the square is released by the session sweep once they are outside). */
    static boolean leave(Player p) { return Native950Instances.leave(p); }

    /** An NPC placed at the tile {@code sourceTile} became inside the instance, fighting with {@code profile}. */
    static NPC spawn(Native950Instances.Instance instance, int npcId, WorldTile sourceTile, Native950NpcCombatProfile profile) {
        return instance.spawn(npcId, sourceTile, profile);
    }

    static boolean tracked(Native950Instances.Instance instance) { return LIVE.containsKey(instance); }

    /** Called by {@link Native950QuestHooks#worldTick}. */
    static void worldTick() {
        if (LIVE.isEmpty()) return;
        for (Map.Entry<Native950Instances.Instance, Callbacks> e : new ArrayList<>(LIVE.entrySet())) {
            Native950Instances.Instance instance = e.getKey(); Callbacks callbacks = e.getValue();
            if (instance.released()) { LIVE.remove(instance); isolated(() -> callbacks.released(instance)); continue; }
            isolated(() -> callbacks.tick(instance));
        }
    }

    /** Called by {@link Native950QuestHooks#onNpcDeath} for every combat death. */
    static void onNpcDeath(Player killer, NPC npc) {
        if (LIVE.isEmpty() || npc == null) return;
        for (Map.Entry<Native950Instances.Instance, Callbacks> e : new ArrayList<>(LIVE.entrySet()))
            if (!e.getKey().released() && e.getKey().npcs().contains(npc)) { Callbacks c = e.getValue(); isolated(() -> c.npcDied(e.getKey(), killer, npc)); }
    }

    /** Logout: the instance rules release the square in {@code Native950Session.close}; the next tick reports it. */
    static void onLogout(Player p) { }

    private static void isolated(Runnable call) {
        try { call.run(); }
        catch (RuntimeException | LinkageError | AssertionError | StackOverflowError broken) {
            System.err.println("[Valthyron952] quest instance callback failed and was isolated: " + broken);
        }
    }
}
