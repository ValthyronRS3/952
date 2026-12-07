package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Equilibrium region borders for world 2. Misthalin and Havenhythe start open. A step or a teleport
 * into any other region is refused until that region is unlocked. A rock is drawn on each tile
 * where a step can actually cross that border, so cliffs, water and closed walls stay clear.
 * The way into Port Sarim is closed with rocks in the stone-wall gap beside the path, not on the walkway past it.
 * The Wizards' Tower stays in Misthalin. The Lumbridge Swamp bridge into Al Kharid is closed with rocks.
 * The objects are sent only to a player who still has one of the two sides locked, and they are not
 * added to the shared collision map, so a player who has both sides walks through.
 */
public final class Native950LeagueGates {
    /** The 1x1 rocks already sitting in the Al Kharid pass. */
    private static final int ROCKS = 75509;
    /** A wall piece from the fence south of the Draynor cabbage patch. */
    private static final int FENCE = 85065;
    private static final Object SPAM = new Object();
    /**
     * Lodestones from the task list, then a pin on each side of a named crossing so the line sits on
     * that gate rather than halfway between two distant lodestones. The Lumbridge Swamp pin keeps the
     * river east of the swamp in Misthalin, and the Wizards' Tower on its own pin so Port Sarim does not claim it.
     * The walkable ways into Al Kharid are the pass and the swamp bridge, and both are rocked.
     * A later pin wins an exact tie.
     */
    private static final int[] SEEDS = {
            3233, 3221, 0, 8, 3105, 3298, 0, 8, 3214, 3376, 0, 8, 3067, 3505, 0, 8, 3298, 3525, 0, 8,
            2967, 3403, 0, 2, 3011, 3215, 0, 2, 2899, 3544, 0, 2, 2878, 3442, 0, 2,
            2689, 3482, 0, 6, 2811, 3449, 0, 6, 2634, 3348, 0, 6, 2529, 3094, 0, 6, 2532, 2871, 0, 6, 2366, 3479, 0, 6,
            2761, 3147, 0, 7, 2954, 3156, 0, 7,
            3297, 3184, 0, 3, 3214, 2954, 0, 3, 3216, 2716, 0, 3,
            3517, 3515, 0, 9, 2712, 3677, 0, 4, 2088, 3911, 0, 4,
            2254, 3149, 0, 10, 2208, 3360, 0, 10, 3143, 3635, 0, 11,
            5431, 2338, 0, 1, 3461, 1519, 0, 5, 1084, 1768, 1, 8,
            3255, 3152, 0, 8, 3112, 3164, 0, 8,
            3264, 3227, 0, 8, 3272, 3227, 0, 3,
            3143, 3523, 0, 8, 3143, 3526, 0, 11,
            3414, 3485, 0, 8, 3422, 3485, 0, 9};

    private static volatile List<Gate> gates = Collections.emptyList();

    private Native950LeagueGates() { }

    /** Equilibrium region of a tile, or 0 when the tile is not on the league map. */
    static int regionAt(int x, int y, int plane) {
        if (lumbridgeCatacombs(x, y)) return 8;
        if (taverleyDungeon(x, y)) return 2;
        if (tzhaarCity(x, y) || karamjaUnderground(x, y)) return 7;
        if (plane != 0) {
            int same = nearest(x, y, plane, 250 * 250);
            if (same != 0) return same;
        }
        return nearest(x, y, 0, Integer.MAX_VALUE);
    }

    /**
     * The catacombs under Lumbridge church, The Blood Pact's dungeon. Those chunks sit nearest the
     * Wilderness seed, so a nearest-seed lookup locked the entrance until Wilderness was unlocked.
     * 15446 is the upper and middle floors. 15957 and 15958 are the lower floors, and 15701-15703,
     * 15959, 16213 and 16214 are the lower floor's edge chunks (world map areas 164 and 165).
     * All of them play Dead and Buried as well.
     */
    /**
     * Taverley Dungeon under Asgarnia (Climb-down steps at 2884,3396 -> 2885,9795). Those underground
     * tiles sit nearest the Fremennik seed on a nearest-seed lookup, so the entrance was refused until
     * Fremennik Province was unlocked. League text: underground areas with an Asgarnia entrance stay
     * Asgarnia. Box covers the main dungeon map (entrance, blue dragons, dusty-key wing).
     */
    private static boolean taverleyDungeon(int x, int y) {
        return x >= 2816 && x <= 2944 && y >= 9664 && y <= 9920;
    }

    /**
     * TzHaar City under the Karamja volcano. Those tiles sit nearest the Canifis seed, so a nearest-seed
     * lookup locked the city until Morytania was unlocked. The box is the city's map area.
     */
    private static boolean tzhaarCity(int x, int y) {
        return Native950QPiratesTreasure.tzhaar(x, y);
    }

    /**
     * Karamja's underground: the Brimhaven Dungeon, the Brimhaven Agility Arena, the volcano dungeon
     * under Crandor, and the adamant dragon dungeon. The first three sit nearest the Fremennik seed
     * and the adamant dragon dungeon sits nearest Canifis, so a nearest-seed lookup locked those
     * landings until the wrong region was unlocked. The boxes are the ones the island already uses.
     */
    private static boolean karamjaUnderground(int x, int y) {
        for (int[] box : Native950QPiratesTreasure.UNDERGROUND) {
            if (box == Native950QPiratesTreasure.TZHAAR_BOX) continue;
            if (x >= box[0] && x <= box[2] && y >= box[1] && y <= box[3]) return true;
        }
        return false;
    }

    private static boolean lumbridgeCatacombs(int x, int y) {
        switch (WorldTile.getRegionId(x, y)) {
            case 15446:
            case 15701: case 15702: case 15703:
            case 15957: case 15958: case 15959:
            case 16213: case 16214:
                return true;
            default:
                return false;
        }
    }

    private static final Object DEV_PASS = new Object();

    /**
     * Lets the next development teleport cross a locked border. Movement checks the request and then
     * the tick that applies it, so the pass covers those two checks and is gone afterwards.
     */
    static void passTeleport(Player player) {
        if (player != null) player.getTemporaryAttributtes().put(DEV_PASS, Integer.valueOf(2));
    }

    static void clearTeleport(Player player) {
        if (player != null) player.getTemporaryAttributtes().remove(DEV_PASS);
    }

    /** False only for a native player on the Equilibrium world stepping into a locked region. */
    public static boolean allow(Entity entity, int x, int y, int plane) {
        if (!(entity instanceof Player)) return true;
        Player player = (Player) entity;
        Object pass = player.getTemporaryAttributtes().get(DEV_PASS);
        if (pass instanceof Integer) {
            int left = ((Integer) pass).intValue();
            if (left > 1) player.getTemporaryAttributtes().put(DEV_PASS, Integer.valueOf(left - 1));
            else player.getTemporaryAttributtes().remove(DEV_PASS);
            return true;
        }
        if (!Native950Leagues.enabled() || !player.isNative950()) return true;
        if (Native950Instances.byRegion(WorldTile.getRegionId(x, y)) != null) return true;
        if (portSarimWall(x, y)) return Native950Leagues.regionOpen(player, 2);
        if (swampBridge(x, y)) return Native950Leagues.regionOpen(player, 3);
        int dest = regionAt(x, y, plane);
        if (dest == 0 || Native950Leagues.regionOpen(player, dest)) return true;
        return dest == regionAt(player.getX(), player.getY(), player.getPlane());
    }

    /**
     * Why a lodestone click should stop before the teleport starts, or null when the landing is open.
     * {@code stone} is the lodestone's name, such as Falador.
     */
    static String lodestoneMessage(Player player, WorldTile arrival, String stone) {
        if (player == null || arrival == null || !Native950Leagues.enabled() || !player.isNative950()) return null;
        int dest = regionAt(arrival.getX(), arrival.getY(), arrival.getPlane());
        if (dest == 0 || Native950Leagues.regionOpen(player, dest)) return null;
        String where = Native950Leagues.regionName(dest);
        String which = stone == null || stone.isEmpty() ? "That lodestone" : "The " + stone + " lodestone";
        return which + " is in " + where + ", which is still locked. Unlock it on the Regions tab.";
    }

    public static void refuse(Player player, int x, int y, int plane) {
        if (player == null || !Native950Leagues.enabled()) return;
        long now = System.currentTimeMillis();
        Object previous = player.getTemporaryAttributtes().get(SPAM);
        if (previous instanceof Long && now - ((Long) previous).longValue() < 2500L) return;
        player.getTemporaryAttributtes().put(SPAM, Long.valueOf(now));
        int region = portSarimWall(x, y) ? 2 : swampBridge(x, y) ? 3 : regionAt(x, y, plane);
        player.sendMessage("You cannot enter " + Native950Leagues.regionName(region)
                + " yet. Unlock it on the Regions tab.");
    }

    /** Entrance scenery inside this scene for a player who still has one of the two sides locked. */
    static List<WorldObject> visible(Player player, int originX, int originY, int plane, int size) {
        if (plane != 0 || player == null || !Native950Leagues.enabled() || Native950Instances.of(player) != null)
            return Collections.emptyList();
        List<Gate> all = entrances();
        int x1 = originX + size, y1 = originY + size;
        List<WorldObject> shown = new ArrayList<WorldObject>();
        for (int i = 0; i < all.size(); i++) {
            Gate gate = all.get(i);
            if (gate.object.getX() < originX || gate.object.getY() < originY
                    || gate.object.getX() >= x1 || gate.object.getY() >= y1) continue;
            if (Native950Leagues.regionOpen(player, gate.sideA) && Native950Leagues.regionOpen(player, gate.sideB))
                continue;
            shown.add(gate.object);
        }
        return shown;
    }

    static boolean wallAt(int x, int y) {
        for (Gate gate : entrances())
            if (gate.object.getX() == x && gate.object.getY() == y) return true;
        return false;
    }

    private static int nearest(int x, int y, int plane, int limit) {
        int best = limit, region = 0;
        for (int i = 0; i < SEEDS.length; i += 4) {
            if (SEEDS[i + 2] != plane) continue;
            int dx = x - SEEDS[i], dy = y - SEEDS[i + 1];
            int distance = dx * dx + dy * dy;
            if (distance <= best) { best = distance; region = SEEDS[i + 3]; }
        }
        return region;
    }

    private static List<Gate> entrances() {
        List<Gate> ready = gates;
        if (!ready.isEmpty() || !Native950Leagues.enabled()) return ready;
        synchronized (Native950LeagueGates.class) {
            if (!gates.isEmpty()) return gates;
            List<Gate> built = new ArrayList<Gate>();
            for (int packed : Native950LeagueCrossings.TILES) {
                int x = packed >>> 16, y = packed & 65535;
                if (x >= 3038 && x <= 3110 && y >= 3205 && y <= 3278) continue;
                rock(built, x, y);
            }
            // Rocks in the gap of the stone wall beside the path into Port Sarim.
            mound(built, 3070, 3275, 8, 2);
            mound(built, 3070, 3276, 8, 2);
            mound(built, 3070, 3277, 8, 2);
            mound(built, 3070, 3278, 8, 2);
            // The bridge from Lumbridge Swamp onto the west bank of Al Kharid.
            mound(built, 3251, 3172, 8, 3);
            mound(built, 3252, 3172, 8, 3);
            mound(built, 3251, 3173, 8, 3);
            mound(built, 3252, 3173, 8, 3);
            mound(built, 3251, 3174, 8, 3);
            mound(built, 3252, 3174, 8, 3);
            // Openings in the fence south of the Draynor cabbage patch.
            wall(built, 3053, 3282);
            wall(built, 3053, 3283);
            wall(built, 3063, 3282);
            wall(built, 3063, 3283);
            wall(built, 3024, 3284);
            wall(built, 3024, 3285);
            gates = Collections.unmodifiableList(built);
            return gates;
        }
    }

    private static void rock(List<Gate> built, int x, int y) {
        int here = regionAt(x, y, 0), other = 0;
        for (int i = 0; i < 4 && other == 0; i++) {
            int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0);
            int ny = y + (i == 2 ? 1 : i == 3 ? -1 : 0);
            int region = regionAt(nx, ny, 0);
            if (region != 0 && region != here) other = region;
        }
        if (here == 0 || other == 0) return;
        built.add(new Gate(ROCKS, 10, 2, x, y, here, other));
    }

    /** The open stretch of the stone wall at x=3070, between the two runs that already stand there. */
    private static boolean portSarimWall(int x, int y) {
        return x == 3070 && y >= 3275 && y <= 3278;
    }

    /** The deck of the bridge from Lumbridge Swamp across to Al Kharid. */
    private static boolean swampBridge(int x, int y) {
        return (x == 3251 || x == 3252) && y >= 3172 && y <= 3174;
    }

    private static void mound(List<Gate> built, int x, int y, int sideA, int sideB) {
        built.add(new Gate(ROCKS, 10, 2, x, y, sideA, sideB));
    }

    private static void wall(List<Gate> built, int x, int y) {
        built.add(new Gate(FENCE, 0, 1, x, y, 8, 2));
    }

    private static final class Gate {
        final WorldObject object;
        final int sideA, sideB;
        Gate(int id, int type, int rotation, int x, int y, int sideA, int sideB) {
            this.object = new WorldObject(id, type, rotation, x, y, 0);
            this.sideA = sideA;
            this.sideB = sideB;
        }
    }
}
