package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * big8 PASS 2 (arc): Goshima's malignant entity (RS3 wiki <i>Jiangshi</i>, "Malignant entity" version 23427).
 *
 * <p>"The malignant entity wanders around the coast of Goshima, surrounded by black particles. If players get caught
 * in the black particles, the entity will first drain their running energy, then their prayer points, and finally
 * their life points in that order. The entity will drain their energy almost immediately, while it takes out chunks
 * of prayer points and life points by 10% of its maximum amount ... If players die to the entity, it is a safe
 * death, and the player will reappear on the docks of Goshima. The entity will never go onto the docks." It leaves the
 * game after the Final Destination miniquest, which is not native, so it is always there (code the gate:
 * {@link #GONE_AFTER_FINAL_DESTINATION}).
 *
 * <p>Placement: the wiki's NPC pin (map 28 4479,1926 = game 2495,11590), wandering 8 tiles (the authored-population maximum), which keeps it on the
 * eastern beach and off the docks at 2448,11593. ASSUMPTIONS (the wiki gives neither): the particles reach 2 tiles
 * from the entity, and a drain step lands every 2 ticks (energy to 0, then 10% of maximum prayer, then 10% of maximum
 * life points). The spirit is not attackable (the cache gives it no options).
 */
final class Native950ArcEntity {
    static final int ENTITY = 23427, RADIUS = 2, CADENCE_TICKS = 2, WANDER = 8;
    static final WorldTile PIN = new WorldTile(2495, 11590, 0);
    static final boolean GONE_AFTER_FINAL_DESTINATION = false;

    private static NPC entity;
    private static int ticks;
    /** The world tick of each player's last life-point drain (for the safe death). */
    private static final Map<Player, Integer> LAST_HIT = new WeakHashMap<>();

    private Native950ArcEntity() { }

    static synchronized int populateRegion(int regionId) {
        if (GONE_AFTER_FINAL_DESTINATION || com.rs.cache.Cache.STORE == null || PIN.getRegionId() != regionId) return 0;
        if (entity != null && !entity.hasFinished()) return 0;
        try {
            WorldTile at = free(PIN);
            if (at == null) return 0;
            entity = NPC.createNative950Diagnostic(ENTITY, at);
            Native950World.getInstance().addAuthoredNpc(entity, null, WANDER);
            return 1;
        } catch (RuntimeException refused) { entity = null; return 0; }
    }

    /** The pin, or the nearest floor-free tile to it (the pin is a map-marker, not always a walkable tile). */
    static WorldTile free(WorldTile pin) {
        World.getRegion(pin.getRegionId(), true);
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            if (World.isFloorFree(pin.getPlane(), pin.getX() + dx, pin.getY() + dy, 1)) return new WorldTile(pin.getX() + dx, pin.getY() + dy, pin.getPlane());
        }
        return null;
    }

    static synchronized NPC entity() { return entity != null && !entity.hasFinished() ? entity : null; }
    static synchronized void worldCleared() { entity = null; LAST_HIT.clear(); }

    static boolean caught(Player p, NPC e) {
        return e != null && p != null && p.getPlane() == e.getPlane() && !p.isDead() && !p.hasFinished()
                && Math.max(Math.abs(p.getX() - e.getX()), Math.abs(p.getY() - e.getY())) <= RADIUS;
    }

    /**
     * One world tick: every player in the particles has their run energy drained at once ("almost immediately", every
     * tick, so regeneration never shields the rest), and on the entity's cadence loses a chunk of prayer, or of life
     * points once prayer is empty.
     */
    static synchronized void worldTick() {
        ticks++;
        NPC e = entity();
        if (e == null) return;
        for (Player p : World.getPlayers()) {
            if (!caught(p, e)) { EXPOSURE.remove(p); continue; }
            Integer before = EXPOSURE.get(p);
            int exposure = before == null ? 1 : before + 1;
            EXPOSURE.put(p, exposure);
            if (p.getRunEnergy() > 0) { p.setRunEnergy(0); if (exposure == 1) p.sendMessage("The malignant entity saps your energy."); }
            if (exposure > 1 && exposure % CADENCE_TICKS == 1) drain(p, e);
        }
    }

    /** Consecutive ticks each player has spent in the particles. */
    private static final Map<Player, Integer> EXPOSURE = new WeakHashMap<>();

    /** One chunk: prayer (10% of maximum), then life points (10% of maximum). Run energy is already gone. */
    static void drain(Player p, NPC e) {
        int maxPrayer = p.getSkills().getLevelForXp(Skills.PRAYER) * 10;
        if (p.getPrayer().getPrayerpoints() > 0) { p.getPrayer().drainPrayer(Math.max(1, maxPrayer / 10), true); return; }
        int damage = Math.max(1, p.getMaxHitpoints() / 10);
        synchronized (Native950ArcEntity.class) { LAST_HIT.put(p, ticks); }
        p.applyHit(new Hit(e, damage, Hit.HitLook.REGULAR_DAMAGE));
    }

    /** "If players die to the entity, it is a safe death": the life-point drain within the last few ticks. */
    static synchronized boolean killedBy(Player p) {
        Integer at = LAST_HIT.get(p);
        return at != null && ticks - at <= 4 && Native950ArcTravel.Island.near(p) == Native950ArcTravel.Island.GOSHIMA;
    }

    static String safeDeath(Player p) { return killedBy(p) ? "The malignant entity drained your soul. You wake on the docks of Goshima." : null; }
    static WorldTile respawnTile(Player p) { return killedBy(p) ? Native950ArcTravel.arrival(Native950ArcTravel.Island.GOSHIMA) : null; }
}
