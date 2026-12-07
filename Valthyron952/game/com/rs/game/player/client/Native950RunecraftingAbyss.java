package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * The Abyss inner ring.
 *
 * RS3 wiki, Abyss: "In the centre of the Abyss is the inner ring, which contains rifts to most of
 * the Runecrafting altars... Entering a rift does not require the corresponding talisman." The
 * fourteen element rifts are therefore the only altar route that needs no key at all, and the one
 * players use for the cosmic, chaos, nature, law, death and blood temples.
 *
 * Every id, type, rotation and tile below is a decoded 950 placement
 * (reports/runecrafting-placement-probe.log, "AREA Abyss inner ring", 15 hits) and every arrival is
 * the same verified floor-free tile the matching mysterious-ruins gateway already uses. The astral
 * altar has no mysterious ruins - it is a walk-in - so its rift lands on the verified approach tile
 * from reports/runecrafting-anchors.tsv instead.
 *
 * NOT implemented, and stated in reports/runecrafting.md: the Mage of Zamorak teleport into the
 * Abyss and the outer-ring obstacles (7154 Passage, 7158 Rock, 7161 Tendrils, 7164 Gap, 7165 Boil,
 * 7168 Eyes). Those six definitions exist in this cache but the placement sweep found no world
 * instance of any of them, so no inbound leg can be bound from cache evidence. Until one is found,
 * the inner ring is reached with ";;nxt runecrafting abyss".
 */
public final class Native950RunecraftingAbyss {
    public static final int CENTRE_RIFT = 7171;
    /** The walk-in astral altar's verified approach tile; it has no mysterious-ruins gateway. */
    private static final WorldTile ASTRAL_ARRIVAL = new WorldTile(2156, 3863, 0);

    private Native950RunecraftingAbyss() { }

    /** One row per inner-ring rift, in the decoded placement order. */
    public enum Rift {
        AIR   ("Air rift",    7139, 4, 1, 3047, 4825, 0, Native950RunecraftingTravel.Gateway.AIR),
        MIND  ("Mind rift",   7140, 4, 1, 3044, 4822, 0, Native950RunecraftingTravel.Gateway.MIND),
        WATER ("Water rift",  7137, 4, 0, 3051, 4833, 0, Native950RunecraftingTravel.Gateway.WATER),
        EARTH ("Earth rift",  7130, 4, 2, 3031, 4825, 0, Native950RunecraftingTravel.Gateway.EARTH),
        FIRE  ("Fire rift",   7129, 4, 2, 3029, 4830, 0, Native950RunecraftingTravel.Gateway.FIRE),
        BODY  ("Body rift",   7131, 4, 1, 3039, 4821, 0, Native950RunecraftingTravel.Gateway.BODY),
        COSMIC("Cosmic rift", 7132, 4, 2, 3028, 4837, 0, Native950RunecraftingTravel.Gateway.COSMIC),
        CHAOS ("Chaos rift",  7134, 4, 3, 3044, 4842, 0, Native950RunecraftingTravel.Gateway.CHAOS),
        ASTRAL("Astral rift", 132613, 4, 3, 3031, 4841, 0, null),
        NATURE("Nature rift", 7133, 4, 3, 3035, 4842, 0, Native950RunecraftingTravel.Gateway.NATURE),
        LAW   ("Law rift",    7135, 4, 0, 3049, 4839, 0, Native950RunecraftingTravel.Gateway.LAW),
        DEATH ("Death rift",  7136, 4, 0, 3050, 4837, 0, Native950RunecraftingTravel.Gateway.DEATH),
        BLOOD ("Blood rift",  7141, 4, 2, 3027, 4834, 0, Native950RunecraftingTravel.Gateway.BLOOD),
        SOUL  ("Soul rift",   7138, 4, 0, 3050, 4829, 0, Native950RunecraftingTravel.Gateway.SOUL);
        public final String cacheName;
        public final Native950RunecraftingTravel.Gateway gateway;
        private final WorldObject object;
        Rift(String cacheName, int id, int type, int rotation, int x, int y, int plane,
             Native950RunecraftingTravel.Gateway gateway) {
            this.cacheName = cacheName; this.gateway = gateway;
            object = new WorldObject(id, type, rotation, x, y, plane);
        }
        public WorldObject object() { return new WorldObject(object); }
        /** The altar-side tile this rift lands on; identical to the gateway's own arrival. */
        public WorldTile destination() {
            return gateway == null ? new WorldTile(ASTRAL_ARRIVAL) : gateway.inside();
        }
    }

    private static boolean same(WorldObject a, WorldObject b) {
        return a != null && a.getId() == b.getId() && a.getType() == b.getType()
                && a.getRotation() == b.getRotation() && a.matches(b);
    }

    /** The decoded rift this object is, or null when it is not an admitted inner-ring rift. */
    public static Rift rift(WorldObject object) {
        if (object == null || !Native950Runecrafting.verifiedObject(object.getId())) return null;
        for (Rift rift : Rift.values()) {
            if (!same(object, rift.object)) continue;
            com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
            if (d == null || !d.loaded || d.transforms != null || !rift.cacheName.equals(d.name)
                    || d.options == null || d.options.length < 1 || !"Exit-through".equals(d.options[0])) return null;
            return rift;
        }
        return null;
    }

    public static boolean handles(WorldObject object, int option) { return option == 1 && rift(object) != null; }

    /**
     * Wall-decoration reach. Every rift is a type-4 wall decoration and is used from the tile it
     * stands on ({@code RouteStrategy.checkWallDecorationInteract} returns true immediately for
     * {@code currentX == targetX && currentY == targetY}). {@code Native950Mining.inReach} is
     * written for ground objects and explicitly excludes the object's own tile, so it can never
     * admit a rift; this asks the engine's own route strategy instead, keeping the arrival rule the
     * client's rather than inventing one.
     */
    static boolean inReach(Player p, WorldObject rift) {
        if (p.getPlane() != rift.getPlane() || p.hasWalkSteps()) return false;
        if (Math.abs(p.getX() - rift.getX()) > 1 || Math.abs(p.getY() - rift.getY()) > 1) return false;
        return com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                p.getX(), p.getY(), p.getPlane(), p.getSize(),
                new com.rs.game.route.strategy.ObjectStrategy(rift), false) == 0
                && !com.rs.game.route.RouteFinder.lastIsAlternative();
    }

    /**
     * Exit through a rift. No talisman, tiara, staff or hood is checked: the Abyss is the keyless
     * route. The guard chain is the mysterious-ruins one, so a walking, teleporting, controller-
     * changed or stale-target player never travels.
     */
    public static boolean enter(Player p, WorldObject object) {
        Rift rift = rift(object);
        if (rift == null || p == null || !p.isNative950() || !Native950Runecrafting.stationary(p)
                || p.getNextWalkDirection() != -1 || p.hasTeleported()
                || !Native950Mining.current(object) || !inReach(p, object)) return false;
        WorldTile arrival = rift.destination();
        World.getRegion(arrival.getRegionId(), true);
        if (Native950MapAreas.resolvedAreaType(arrival.getX(), arrival.getY()) < 0
                || !World.isFloorFree(arrival.getPlane(), arrival.getX(), arrival.getY())
                || !p.getControlerManager().processObjectTeleport(arrival)) return false;
        p.getActionManager().forceStop();
        if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(arrival);
        Native950RunecraftingProgress.enteredViaAbyss(p, true);
        Native950LeaguesGlobal.abyssAltar(p);
        p.sendMessage("You step through the rift and the Abyss spits you out beside the altar.");
        return true;
    }

    public static void verifyCacheBindings() {
        for (Rift rift : Rift.values())
            if (!handles(rift.object, 1))
                throw new IllegalStateException("Unverified 950 Abyss rift " + rift);
        if (!Native950Runecrafting.verifiedObject(CENTRE_RIFT))
            throw new IllegalStateException("Unverified 950 Abyssal rift " + CENTRE_RIFT);
    }
}
