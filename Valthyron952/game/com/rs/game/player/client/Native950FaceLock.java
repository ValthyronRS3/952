package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * The lifetime of a face-entity lock a native feature takes when it turns the player to an NPC.
 *
 * <p>{@code Entity.setNextFaceEntity(target)} is not a one-tick mask: it also stores
 * {@code lastFaceEntity}, and {@code Entity.processMovement} re-aims the model at that entity on
 * <b>every</b> tick afterwards. Nothing in the engine ever ends that, so a feature that locks
 * facing and never calls {@code setNextFaceEntity(null)} leaves the player looking over their
 * shoulder at the NPC for the rest of the session. The skilling features that stop cleanly
 * ({@code Native950Fishing.stop}, {@code Native950Hunter.stop}, {@code Native950Divination.stop},
 * {@code Native950Falconry}, {@code Native950Barehanded}, {@code Native950MeleeCombat}) clear it in
 * their stop path; the features that only open a screen - shops, and the NPC dialogues - had no
 * stop path to clear it in. That is the live bug: "when I trade a shop keeper and then click away
 * my character faces the shop keeper the whole time they are walking away."
 *
 * <p>The lock's lifetime is not the screen's: retail keeps the player facing the NPC after the
 * window closes and turns them away when they <b>move</b>. So a lock taken here ends when the
 * player leaves the tile they took it on, when a teleport is queued, or when the target leaves the
 * world - checked once per tick from {@code Native950Interactions.afterMovement}, after the
 * authoritative movement of the same tick, so the clearing mask rides the first frame in which the
 * player has actually moved.
 *
 * <p>Only locks taken through {@link #lock} are managed. If anything else writes the player's face
 * entity afterwards ({@code Native950MeleeCombat} re-asserts it every tick while fighting) the
 * recorded index no longer matches and this class forgets the lock instead of fighting the new
 * owner; a re-assertion of the same lock in the same tick ({@code getNextFaceEntity() != -2})
 * restarts the lifetime rather than ending it, so a stale callback can neither clear a live lock
 * nor keep a dead one alive.
 */
public final class Native950FaceLock {

    /** Key in the player's temporary attributes; one lock per player. */
    private static final Object LOCK = new Object();

    /** {@code Entity.nextFaceEntity} when nothing asked for a face-entity mask this tick. */
    static final int NO_REQUEST = -2;

    /** One live lock: who is being faced, and where the player stood when it was taken. */
    private static final class Held {
        final int clientIndex;
        final Entity target;
        int x, y, plane;
        Held(Entity target, Player player) {
            this.target = target;
            this.clientIndex = target.getClientIndex();
            anchor(player);
        }
        void anchor(Player player) { x = player.getX(); y = player.getY(); plane = player.getPlane(); }
        boolean moved(Player player) {
            return player.getX() != x || player.getY() != y || player.getPlane() != plane
                    || player.hasTeleported() || player.getNextWorldTile() != null;
        }
        boolean gone(Player player) {
            if (target == null || target.hasFinished() || target.isDead()) return true;
            if (target instanceof NPC && !World.containsNPC((NPC) target)) return true;
            return target.getPlane() != player.getPlane();
        }
    }

    private Native950FaceLock() { }

    /**
     * Turns {@code player} to {@code target} and records the lock so it can be ended again.
     *
     * <p>Callers lock only once the screen or action the lock belongs to has actually started, so
     * a refused open never leaves the player facing an NPC it did not open.
     */
    public static void lock(Player player, Entity target) {
        if (player == null || target == null) return;
        player.setNextFaceEntity(target);
        if (!player.isNative950() || player.getTemporaryAttributtes() == null) return;
        player.getTemporaryAttributtes().put(LOCK, new Held(target, player));
    }

    /**
     * Ends the lock now (logout, or a feature that knows the player has left the NPC). The face
     * entity is cleared only while it is still the one this class locked.
     */
    public static void release(Player player) {
        if (player == null || player.getTemporaryAttributtes() == null) return;
        Object value = player.getTemporaryAttributtes().remove(LOCK);
        if (!(value instanceof Held)) return;
        if (player.getLastFaceEntity() == ((Held) value).clientIndex) player.setNextFaceEntity(null);
    }

    /**
     * One tick of the lock's lifetime; called from {@code Native950Interactions.afterMovement}
     * after the authoritative movement of this tick.
     */
    public static void tick(Player player) {
        if (player == null || player.getTemporaryAttributtes() == null) return;
        Object value = player.getTemporaryAttributtes().get(LOCK);
        if (!(value instanceof Held)) return;
        Held held = (Held) value;
        // Somebody else owns the player's facing now: stop managing it rather than clear it.
        if (player.getLastFaceEntity() != held.clientIndex) { player.getTemporaryAttributtes().remove(LOCK); return; }
        // Re-asserted this tick, or carried by a force movement the feature owns: the lifetime
        // restarts from wherever the player now stands.
        if (player.getNextFaceEntity() != NO_REQUEST || player.isNative950ForceMovementActive()) { held.anchor(player); return; }
        if (!held.moved(player) && !held.gone(player)) return;
        player.getTemporaryAttributtes().remove(LOCK);
        player.setNextFaceEntity(null);
    }

    /** True while this class is managing a face-entity lock for the player (tests). */
    public static boolean held(Player player) {
        return player != null && player.getTemporaryAttributtes() != null
                && player.getTemporaryAttributtes().get(LOCK) instanceof Held;
    }
}
