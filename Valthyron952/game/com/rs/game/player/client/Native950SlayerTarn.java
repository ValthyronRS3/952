package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/** Tarn's post-miniquest Slayer chamber, located using the Wiki's exact map-30 subarea transforms. */
public final class Native950SlayerTarn {
    private Native950SlayerTarn() { }
    static final WorldTile RING = new WorldTile(3185, 4598, 0);
    static final WorldTile OUTSIDE = new WorldTile(3185, 4601, 0), INSIDE = new WorldTile(3149, 4644, 0);
    private static final String DRAIN = "native950.slayer.tarn.drain";
    private static Object verifiedStore;

    static synchronized void verifyCacheBindings() {
        if (Cache.STORE != null && verifiedStore == Cache.STORE) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Tarn requires the paired read-only cache");
        pin(20871, "947012a531e5440432c3c79839d5271dadf6aff675a23fa3179dfc4678eedc63");
        pin(20466, "562fdd5a8c880383c388a292038ac16d0894c9a1445d5193f96bbeaac6b60964");
        verifiedStore = Cache.STORE;
    }
    private static void pin(int id, String expected) {
        byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
        if (raw == null || !expected.equals(Native950NativeCombatRows.hash(raw)))
            throw new IllegalStateException("Tarn passage definition changed: " + id);
    }
    static String refusal(Player player, boolean chamber) {
        if (!Native950SlayerRequirements.questDone(player, "Haunted Mine")) return "You need to complete Haunted Mine to enter Tarn's Lair.";
        if (chamber && !Native950SlayerRequirements.questDone(player, "Lair of Tarn Razorlor"))
            return "You need to complete Lair of Tarn Razorlor to enter the terror dog chamber.";
        return null;
    }
    private static boolean entrance(WorldObject o) {
        return o != null && o.getId() == 20871 && o.getType() == 10 && o.getRotation() == 3
                && o.getX() == 3185 && o.getY() == 4602 && o.getPlane() == 0;
    }
    private static boolean exit(WorldObject o) {
        return o != null && o.getId() == 20466 && o.getType() == 10 && o.getRotation() == 1
                && o.getX() == 3149 && o.getY() == 4643 && o.getPlane() == 0;
    }
    static boolean accepts(WorldObject object, int option) { return option == 1 && (entrance(object) || exit(object)); }
    static WorldTile approach(WorldObject object) { return entrance(object) ? OUTSIDE : INSIDE; }
    static String use(Player player, WorldObject object, int option) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.hasWalkSteps() || !accepts(object, option)
                || !player.matches(approach(object)) || !Native950Mining.current(object)) return "That passage is unavailable.";
        if (entrance(object)) { String denied = refusal(player, true); if (denied != null) return denied; }
        verifyCacheBindings();
        WorldTile to = entrance(object) ? INSIDE : OUTSIDE;
        World.getRegion(to.getRegionId(), true);
        if (!World.isFloorFree(0, to.getX(), to.getY(), 1)) return "The other end of this passage is unavailable.";
        player.useStairs(-1, to, 0, 1);
        return null;
    }
    /** Wiki: terror-dog chamber drains ten Prayer points every two ticks; the ring arrival room does not. */
    public static void tick(Player player) {
        if (player == null) return;
        if (!player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.getPlane() != 0 || player.getX() < 3137 || player.getX() > 3166
                || player.getY() < 4644 || player.getY() > 4658) {
            player.getTemporaryAttributtes().remove(DRAIN); return;
        }
        if (Boolean.TRUE.equals(player.getTemporaryAttributtes().remove(DRAIN))) player.getPrayer().drainPrayer(10, true);
        else player.getTemporaryAttributtes().put(DRAIN, Boolean.TRUE);
    }
}
