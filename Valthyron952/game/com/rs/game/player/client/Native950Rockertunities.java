package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rockertunities (RS3 wiki Mining#Rockertunities). On first mining a core rock a same-type rock up to six game
 * squares away becomes a rockertunity; clicking it multiplies one swing by x4 (x5/x6 at the rock's levels, always x4
 * for concentrated coal), replaces the random damage roll with the rounded-down average and then starts a 24-36 s
 * cooldown that runs whether or not the player is mining.
 *
 * <p>SKILLS15 mining: retail shows the rockertunity as a pale-yellow particle cloud on the rock (wiki File:Rockertunity.gif),
 * not a chat line; {@link Native950MiningEffects#rockertunity} draws spot 7164/7165 for the owner every two ticks until
 * the rockertunity is mined, the player leaves the area (more than {@link #AREA} squares or another plane) or starts on a
 * different rock type. Ending it also sends MAP_ANIM -1, so the cloud cannot stay on the rock after those three cases.
 * The swing itself shows hitmark 239 "x%1 damage!" ({@link Native950MiningHitsplats}).</p>
 */
public final class Native950Rockertunities {

    private static final String KEY = "native950.mining.rockertunity";
    private static final int RANGE = 6;
    /** "leaves the area": the scene's local view distance (APPROX (wiki silent): 16 squares from the rock). */
    static final int AREA = 16;
    private static final long MIN_COOLDOWN_MS = 24000L, MAX_COOLDOWN_MS = 36000L;

    private Native950Rockertunities() { }

    static final class State {
        String rockKey;
        int objectId, x, y, plane;
        long cooldownUntil;
        boolean active;
        WorldObject target;
        com.rs.game.tasks.WorldTask highlight;
    }

    static State state(Player player) {
        Object saved = player.getTemporaryAttributtes().get(KEY);
        if (saved instanceof State) return (State) saved;
        State fresh = new State();
        player.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }

    public static void clear(Player player) {
        State state = state(player);
        WorldObject shown = state.target;
        state.active = false;
        state.rockKey = null;
        state.target = null;
        if (state.highlight != null) { state.highlight.stop(); state.highlight = null; }
        if (shown != null) Native950MiningEffects.clearRockertunity(player, shown);
    }

    /** Owner-only cloud, re-sent every two ticks while the same rockertunity is live and the owner is in the area. */
    private static void highlight(final Player player, final State state, final WorldObject target) {
        if (state.highlight != null) state.highlight.stop();
        Native950MiningEffects.rockertunity(player, target);
        state.highlight = new com.rs.game.tasks.WorldTask() {
            @Override public void run() {
                if (!state.active || state.target != target || player.hasFinished() || !player.isActive()) { stop(); if (state.highlight == this) state.highlight = null; return; }
                if (player.getPlane() != target.getPlane() || Math.max(Math.abs(player.getX() - target.getX()), Math.abs(player.getY() - target.getY())) > AREA) {
                    clear(player); // "leaves the area"
                    return;
                }
                Native950MiningEffects.rockertunity(player, target);
            }
        };
        com.rs.game.tasks.WorldTasksManager.schedule(state.highlight, Native950MiningEffects.ROCKERTUNITY_REFRESH_TICKS - 1, Native950MiningEffects.ROCKERTUNITY_REFRESH_TICKS - 1);
    }

    /** A rockertunity vanishes when the player starts mining a different type of rock. */
    public static void mining(Player player, Native950MiningData.Rock row) {
        State state = state(player);
        if (state.active && !row.key.equals(state.rockKey)) clear(player);
    }

    /**
     * Consumes an active rockertunity if this is the rock it spawned on. Returns the swing multiplier, or 0 when the
     * swing is ordinary.
     */
    public static int consume(Player player, WorldObject rock, Native950MiningData.Rock row) {
        State state = state(player);
        if (!state.active || !row.key.equals(state.rockKey) || rock.getId() != state.objectId
                || rock.getX() != state.x || rock.getY() != state.y || rock.getPlane() != state.plane) return 0;
        clear(player);
        state.cooldownUntil = System.currentTimeMillis()
                + MIN_COOLDOWN_MS + ThreadLocalRandom.current().nextLong(MAX_COOLDOWN_MS - MIN_COOLDOWN_MS + 1);
        // Magic golem outfit and Brooch of the Gods: "+1 rockertunity multiplier" each.
        int multiplier = Native950Powerbursts.opportunity(player, row.rockertunityMultiplier(player.getSkills().getLevel(Skills.MINING)) + Native950MiningBoosts.rockertunityBonus(player));
        // SKILLS15 mining: hitmark 239 "x%1 damage!" (retail rockertunity hitsplat) replaces the invented chat line.
        Native950MiningHitsplats.rockertunity(player, multiplier);
        return multiplier;
    }

    /**
     * Called after a swing on a rock that has rockertunities. Spawns one on a same-type rock within six squares when
     * none is active and the cooldown has elapsed.
     */
    public static void afterSwing(Player player, WorldObject mined, Native950MiningData.Rock row) {
        if (!row.rockertunity) return;
        State state = state(player);
        if (state.active || System.currentTimeMillis() < state.cooldownUntil) return;
        WorldObject target = pick(player, mined, row);
        if (target == null) return;
        state.active = true;
        state.rockKey = row.key;
        state.objectId = target.getId();
        state.x = target.getX();
        state.y = target.getY();
        state.plane = target.getPlane();
        state.target = target;
        highlight(player, state, target); // SKILLS15 mining: the cloud replaces the invented compass chat line
    }

    /** Nearest same-type rock within six squares, never the rock being mined. */
    private static WorldObject pick(Player player, WorldObject mined, Native950MiningData.Rock row) {
        WorldObject best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int regionId : player.getMapRegionsIds()) {
            Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
            if (objects == null) continue;
            for (WorldObject candidate : objects.values()) {
                if (candidate == null || candidate.getPlane() != mined.getPlane()) continue;
                int distance = Math.max(Math.abs(candidate.getX() - mined.getX()), Math.abs(candidate.getY() - mined.getY()));
                if (distance < 1 || distance > RANGE || distance >= bestDistance) continue;
                if (candidate.getId() == mined.getId() && candidate.getX() == mined.getX()
                        && candidate.getY() == mined.getY()) continue;
                if (Native950Mining.rock(candidate) != row) continue;
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    static String direction(WorldObject from, WorldObject to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY();
        StringBuilder text = new StringBuilder();
        if (dy > 0) text.append("north"); else if (dy < 0) text.append("south");
        if (dx > 0) text.append("east"); else if (dx < 0) text.append("west");
        return text.length() == 0 ? "same spot" : text.toString();
    }
}
