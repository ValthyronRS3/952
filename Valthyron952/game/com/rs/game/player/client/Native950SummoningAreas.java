package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/**
 * SKILLS11P2 summoning: [[Summoning]] "Forbidden areas for familiars" (29 Sep 2026) that this port can recognise.
 * <ul>
 * <li>"Familiars cannot be summoned at a big obelisk, although those that are already summoned can be brought to one":
 * a summon is refused within {@link #OBELISK_RANGE} tiles of an infusing (big) obelisk. APPROX (wiki silent on the
 * distance): 3 tiles from the obelisk's footprint.</li>
 * </ul>
 * Already enforced before this pass (Native950Familiars.allowed / summon): building mode, Barrows crypts (not Rise of the Six),
 * the TzHaar Fight Cave (Jad wave), Pest Control and other controller areas (canSummonFamiliar), Daemonheim, Dominion Tower
 * and the dream/culinaromancer instances. Not built (no verified area bounds in this port): Tears of Guthix, Nature Grotto,
 * the POH aquarium, Keldagrim/Dorgesh-Kaan stations, The Pit, Golrie's Strongroom, the Brimhaven Agility Dungeon, the
 * Lumbridge Crater and the "returns to the spirit plane" areas (Grand Exchange, Oo'glog spas, Varrock Museum, Fish Flingers,
 * Fight Cauldron).
 */
public final class Native950SummoningAreas {
    private Native950SummoningAreas() { }
    static final int OBELISK_RANGE = 3;

    /** Null when a new familiar may be summoned here, else the refusal. */
    static String summonRefusal(Player p) {
        return nearBigObelisk(p) ? "You cannot summon a familiar this close to the obelisk." : null;
    }

    static boolean nearBigObelisk(Player p) {
        int reach = OBELISK_RANGE + 3; // base tiles of an obelisk up to 3x3 whose footprint is within range
        java.util.Set<Integer> regions = new java.util.HashSet<>();
        for (int x = p.getX() - reach; x <= p.getX() + reach; x += reach) for (int y = p.getY() - reach; y <= p.getY() + reach; y += reach)
            regions.add(((x >> 6) << 8) | (y >> 6));
        for (int id : regions) {
            Region region = World.getRegion(id, false);
            if (region == null) continue;
            java.util.List<WorldObject> all = new java.util.ArrayList<>();
            java.util.List<WorldObject> map = region.getAllObjects();
            if (map != null) for (WorldObject o : map) if (!region.getRemovedOriginalObjects().contains(o)) all.add(o);
            if (region.getSpawnedObjects() != null) all.addAll(region.getSpawnedObjects());
            for (WorldObject o : all) {
                if (o == null || o.getPlane() != p.getPlane() || Math.abs(o.getX() - p.getX()) > reach || Math.abs(o.getY() - p.getY()) > reach) continue;
                if (!Native950Summoning.isObelisk(o)) continue;
                int sx = o.getDefinitions().sizeX, sy = o.getDefinitions().sizeY;
                int dx = Math.max(0, Math.max(o.getX() - p.getX(), p.getX() - (o.getX() + sx - 1)));
                int dy = Math.max(0, Math.max(o.getY() - p.getY(), p.getY() - (o.getY() + sy - 1)));
                if (Math.max(dx, dy) <= OBELISK_RANGE) return true;
            }
        }
        return false;
    }
}
