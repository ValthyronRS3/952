package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.network.packet.impl.ObjectHandler;

import java.security.MessageDigest;

/**
 * Generic object navigation: doors, gates, staircases, ladders and trapdoors.
 *
 * <p>Before this class the native router had no navigation at all. Climbing worked only inside
 * Agility courses and Dungeoneering, each of which carries its own movement code, so every other
 * door and staircase in the world fell through {@code Native950Interactions.skillOption} and was
 * refused with "That object action is not available yet". Two fourth-pass skill audits reported the
 * same blocker from opposite ends of the map: Prayer could not reach the Ectofuntus because its
 * stairs, trapdoor and ladder were unreachable, and Necromancy's City of Um trolls stood outside a
 * cave whose transitions were never wired.
 *
 * <p>Everything here is driven by the option <em>name</em> on the object definition rather than by
 * object id, so it needs no per-object table and covers the whole world at once. Of the 140,252
 * object definitions in the 950 cache, 27,154 carry a real option and 7,460 carry a navigation
 * option; this class claims the door, gate, staircase and ladder subset of those.
 *
 * <p>The mechanics themselves are the original 910 ones, which are proven and stay authoritative:
 * {@link ObjectHandler#handleGate(Player, WorldObject, long)} for a two-leaf gate,
 * {@link ObjectHandler#handleDoor(Player, WorldObject, long)} for a single door swing, and
 * {@link Player#useStairs(int, WorldTile, int, int)} for the plane change. Both already reach the
 * 950 client: the door swing publishes through {@code LOC_DEL} + {@code LOC_ADD_CHANGE} (the same
 * verified packets that turn a tree into a stump), and the plane change publishes through
 * {@code setNextWorldTile}, which Agility already uses to move players onto planes 1 and 2.
 *
 * <h2>What this class deliberately does not do</h2>
 * <ul>
 * <li><b>{@code Enter}, {@code Exit} and every ground-level {@code Climb-down}</b> are answered only
 * where a validated row exists: the exact Um links in {@link Native950ObjectTransitions} and the
 * placement-keyed destination table in {@link Native950ObjectDestinations} (the harvested and
 * re-validated 910 landmark destinations plus the hand-added town passages). Other cave mouths and
 * portals have destinations not derivable from the object: the cache stores no destination and the
 * tile underneath is not the answer, so they stay refused rather than teleport players into the
 * void.</li>
 * <li><b>The player is not walked through an opened door.</b> The door opens and its clipping is
 * lifted, exactly as in the 910 engine; the next step is the player's.</li>
 * </ul>
 */
public final class Native950ObjectNavigation {

    /**
     * Placement types a door can occupy. A door is a wall, so only the wall-shaped placements
     * qualify for ordinary "Door" names; that separates a door's "Open" from a chest's or a
     * cupboard's, which sit on scenery placements (type 10) and must keep falling through to their
     * own handlers. Named gates ({@link #isGate}) are the exception: the 950 wilderness map puts
     * several Gate leaves on type 10 (for example 64833 and 65386), and those still swing through
     * {@link ObjectHandler#handleDoor}/{@link ObjectHandler#handleGate}.
     */
    private static final int STRAIGHT_WALL_TYPE = 0, DIAGONAL_WALL_TYPE = 9;

    /** The 910 default: an opened door swings shut again after a minute. */
    private static final long DOOR_RESET_MILLIS = 60000L;

    /** Ladder climb emote, as used by the original {@code handleLadder}. */
    private static final int LADDER_SEQUENCE = 828;

    /**
     * Raw index-20 definition of {@link #LADDER_SEQUENCE} in this cache. Pinned the same way
     * {@code Native950LodestoneTeleport} pins its teleport sequences: the animation is the only
     * cache identity this class depends on, because everything else is option-name driven.
     */
    private static final String LADDER_SEQUENCE_SHA256 =
            "27cdfbcc22fdfdc5d0aedc38290a5f9f682c833f9b5f4b0ddb0b5212132a3929";

    private static Boolean verifiedSequence;

    private Native950ObjectNavigation() { }

    /** Movement this class can perform for an option, or {@link Kind#NONE}. */
    enum Kind { NONE, DOOR, UP, DOWN, AMBIGUOUS_CLIMB, TOP, BOTTOM }

    /**
     * r6/worldnav: an underground (y &gt;= 6400) same-tile climb is only trusted when the plane it
     * leads to carries the other end of the passage - a climb object leading back within this many
     * tiles of the object. 282 of the 630 unanswered underground up-climbs have that partner on the
     * same tile and 59 more within four tiles (Keldagrim stairs among them); the remaining 289
     * have no way back down anywhere near the arrival, which is the void the same-tile rule used to
     * drop players into (tools/worldnav/WorldnavScan.java, mode partners).
     */
    static final int UNDERGROUND_Y = 6400, PARTNER_RADIUS = 4;

    /**
     * Whether this object/option pair is ordinary navigation.
     *
     * <p>Called from {@code Native950Interactions.skillOption} to claim the click, and again from
     * the dispatch branch after the walk completes, so it must stay a pure predicate.
     */
    public static boolean accepts(WorldObject object, int option) {
        return Native950ObjectTransitions.accepts(object, option) || Native950ObjectDestinations.accepts(object, option)
                || kind(object, option) != Kind.NONE;
    }

    static Kind kind(WorldObject object, int option) {
        if (object == null || option < 1 || option > 5) return Kind.NONE;
        ObjectDefinitions definitions = object.getDefinitions();
        if (definitions == null || definitions.options == null
                || option > definitions.options.length) return Kind.NONE;
        String name = definitions.options[option - 1];
        if (name == null || name.isEmpty() || "null".equals(name)) return Kind.NONE;
        if (isDoorOption(name)) {
            // Wall doors and named gates (including type-10 wilderness Gate leaves). Chests and
            // cupboards also carry Open on type 10, but isGate rejects them by definition name.
            if (isWallPlacement(object) || isGate(object) || isChurchDoor(object)) return Kind.DOOR;
            return Kind.NONE;
        }
        return climbKind(name);
    }

    private static boolean isDoorOption(String option) {
        return "Open".equalsIgnoreCase(option) || "Close".equalsIgnoreCase(option)
                || "Go-through".equalsIgnoreCase(option) || "Walk-through".equalsIgnoreCase(option);
    }

    private static boolean isWallPlacement(WorldObject object) {
        return object.getType() == STRAIGHT_WALL_TYPE || object.getType() == DIAGONAL_WALL_TYPE;
    }

    /** Up, down, or the ambiguous "Climb" that retail answers with a two-option dialogue. */
    static Kind climbKind(String option) {
        if ("Climb-up".equalsIgnoreCase(option) || "Climb up".equalsIgnoreCase(option)
                || "Ascend".equalsIgnoreCase(option)) return Kind.UP;
        if ("Climb-down".equalsIgnoreCase(option) || "Climb down".equalsIgnoreCase(option)
                || "Descend".equalsIgnoreCase(option)) return Kind.DOWN;
        if ("Climb".equalsIgnoreCase(option)) return Kind.AMBIGUOUS_CLIMB;
        if (isTopOption(option)) return Kind.TOP;
        if (isBottomOption(option)) return Kind.BOTTOM;
        return Kind.NONE;
    }

    /**
     * r6/worldnav: the eight spellings the 950 cache uses for "all the way up/down" (option census,
     * reports/probes/navigation-option-census-950.tsv): the Mill Lane Mill ladder's "Climb top",
     * the Cooks' Guild staircase's "Climb-top", the castle staircases' "Climb top floor" and the
     * Grand Tree ladder's "Top floor".
     */
    static boolean isTopOption(String option) {
        return "Climb top".equalsIgnoreCase(option) || "Climb-top".equalsIgnoreCase(option)
                || "Climb top floor".equalsIgnoreCase(option) || "Top floor".equalsIgnoreCase(option);
    }

    static boolean isBottomOption(String option) {
        return "Climb bottom".equalsIgnoreCase(option) || "Climb-bottom".equalsIgnoreCase(option)
                || "Climb bottom floor".equalsIgnoreCase(option) || "Bottom floor".equalsIgnoreCase(option);
    }

    /** +1 when an option leads up, -1 down, 2 for the bare "Climb" that goes either way, 0 otherwise. */
    static int direction(String option) {
        if (option == null) return 0;
        Kind kind = climbKind(option);
        if (kind == Kind.UP || kind == Kind.TOP) return 1;
        if (kind == Kind.DOWN || kind == Kind.BOTTOM) return -1;
        return kind == Kind.AMBIGUOUS_CLIMB ? 2 : 0;
    }

    /** Whether any option of this definition climbs the given way (+1 up, -1 down). */
    static boolean climbs(ObjectDefinitions definitions, int way) {
        if (definitions == null || definitions.options == null) return false;
        for (String option : definitions.options) {
            int direction = direction(option);
            if (direction == way || direction == 2) return true;
        }
        return false;
    }

    /**
     * The plane at the top (or bottom) of the object's own stack: walk plane by plane while the next
     * plane carries a climb object overlapping the current one's footprint that leads BACK (proving
     * it is the same ladder or staircase) and stop at the first one that does not lead ONWARD. The
     * Mill Lane Mill ladder is 36795 (plane 0, "Climb up|Climb top"), 36796 (plane 1, "Climb|Climb
     * up|Climb down") and 36797 (plane 2, "Climb down|Climb bottom"), so its top is plane 2; the
     * Cooks' Guild staircase's top piece 24075 sits inside the 2x2 footprint of 24073/24074.
     *
     * @return the end plane, or -1 when the object does not stack at all
     */
    static int stackEnd(WorldObject object, boolean up) {
        if (object == null) return -1;
        int step = up ? 1 : -1, end = object.getPlane();
        WorldObject current = object;
        for (int next = object.getPlane() + step; next >= 0 && next <= 3; next += step) {
            WorldObject link = overlappingClimb(current, next, -step);
            if (link == null) break;
            end = next;
            current = link;
            if (!climbs(link.getDefinitions(), step)) break;
        }
        return end == object.getPlane() ? -1 : end;
    }

    /** A climb object on {@code plane} whose footprint overlaps {@code object}'s and that climbs {@code way}. */
    private static WorldObject overlappingClimb(WorldObject object, int plane, int way) {
        int[] box = footprint(object);
        for (int x = box[0]; x <= box[2]; x++) for (int y = box[1]; y <= box[3]; y++) {
            for (int dx = -7; dx <= 0; dx++) for (int dy = -7; dy <= 0; dy++) {
                WorldObject[] here = objectsAt(x + dx, y + dy, plane);
                if (here == null) continue;
                for (WorldObject candidate : here) {
                    if (candidate == null || !climbs(candidate.getDefinitions(), way)) continue;
                    int[] other = footprint(candidate);
                    if (other[0] <= box[2] && other[2] >= box[0] && other[1] <= box[3] && other[3] >= box[1]) return candidate;
                }
            }
        }
        return null;
    }

    /** Inclusive min-x, min-y, max-x, max-y of a placement, honouring rotation. */
    static int[] footprint(WorldObject object) {
        ObjectDefinitions definitions = object.getDefinitions();
        int sizeX = definitions == null ? 1 : Math.max(1, definitions.sizeX), sizeY = definitions == null ? 1 : Math.max(1, definitions.sizeY);
        if ((object.getRotation() & 1) == 1) { int swap = sizeX; sizeX = sizeY; sizeY = swap; }
        return new int[] { object.getX(), object.getY(), object.getX() + sizeX - 1, object.getY() + sizeY - 1 };
    }

    private static WorldObject[] objectsAt(int x, int y, int plane) {
        com.rs.game.Region region = World.getRegion(WorldTile.getRegionId(x, y), true);
        return region == null ? null : region.getAllObjects(plane, x & 63, y & 63);
    }

    /**
     * Whether the plane a same-tile climb leads to holds the other end of the passage: a climb object
     * leading back within {@link #PARTNER_RADIUS} tiles of the object. Only consulted underground.
     */
    static boolean hasPartner(WorldObject object, int plane, boolean up) {
        int way = up ? -1 : 1;
        for (int dx = -PARTNER_RADIUS; dx <= PARTNER_RADIUS; dx++) for (int dy = -PARTNER_RADIUS; dy <= PARTNER_RADIUS; dy++) {
            WorldObject[] here = objectsAt(object.getX() + dx, object.getY() + dy, plane);
            if (here == null) continue;
            for (WorldObject candidate : here) if (candidate != null && climbs(candidate.getDefinitions(), way)) return true;
        }
        return false;
    }

    /**
     * Performs the movement. The router has already walked the player to the object, confirmed it
     * is still the object that was clicked, and checked reach, so this only has to validate the
     * destination and hand off to the 910 mechanics.
     *
     * @return a refusal message, or {@code null} when the movement was started
     */
    public static String use(Player player, WorldObject object, int option) {
        if (Native950ObjectTransitions.accepts(object, option)) return Native950ObjectTransitions.use(player, object, option);
        // A validated table row (a fixed arrival tile, or an open/close swap) beats the same-tile
        // guess below: it is the only place a ground-level Climb-down, an Enter or a two-tile
        // staircase gets a real destination.
        if (Native950ObjectDestinations.accepts(object, option)) return Native950ObjectDestinations.use(player, object, option);
        Kind kind = kind(object, option);
        if (kind == Kind.NONE) return "That object action is not available yet";
        if (player.isLocked()) return "You cannot do that right now";
        if (kind == Kind.DOOR) {
            // A gate is TWO leaves. handleDoor swings only the one that was clicked, which on a
            // double gate leaves the other half standing in the gap - the passage stays blocked and
            // the gate looks half-broken. ObjectHandler.handleGate locates the partner leaf and
            // swings both, and returns false when there is no partner, so a single door falls
            // through to handleDoor exactly as before. The name set is the 910 engine's own: its two
            // name-driven switches route "gate"/"large door"/"metal door" and "gates"/"gate"/"metal
            // door" to handleGate, and the first of them falls back to handleDoor in the same way.
            //
            // Lumbridge church doors are that same pair shape under the name "Church door"
            // (37002 at 3239,3209 and 36999 at 3239,3210, both rotation 2). They are not in the
            // gate name set, so one leaf used to swing into the opening and the other stayed shut
            // in the middle. handleGate turns the two leaves to opposite rotations. The opened
            // leaves are spawned objects, which handleDoor and handleGate both refuse, so a click
            // on an open leaf closes the pair instead of saying the door will not budge.
            if (isChurchDoor(object)) {
                if (World.isSpawnedObject(object))
                    return closeChurchDoor(object) ? null : "That door will not budge";
                if (ObjectHandler.handleGate(player, object, DOOR_RESET_MILLIS)) return null;
            }
            if (isGate(object) && ObjectHandler.handleGate(player, object, DOOR_RESET_MILLIS)) return null;
            return ObjectHandler.handleDoor(player, object, DOOR_RESET_MILLIS)
                    ? null : "That door will not budge";
        }
        if (kind == Kind.AMBIGUOUS_CLIMB) return climbBoth(player, object);
        if (kind == Kind.TOP || kind == Kind.BOTTOM) return climbStack(player, object, kind == Kind.TOP);
        return climb(player, object, kind == Kind.UP);
    }

    /**
     * r6/worldnav: "Climb top" / "Climb bottom" go to the end of the object's own stack. The player
     * lands on their own tile at that plane, as the same-tile rule does, but only when that tile is
     * a free floor there; otherwise on a free tile beside the top (bottom) piece that reaches it.
     */
    private static String climbStack(Player player, WorldObject object, boolean up) {
        int destination = stackEnd(object, up);
        if (destination < 0 || destination == player.getPlane())
            return up ? "You cannot climb any higher here." : "You cannot climb any lower here.";
        WorldTile arrival = new WorldTile(player.getX(), player.getY(), destination);
        if (!World.isFloorFree(destination, arrival.getX(), arrival.getY()) || !freeNeighbour(arrival)) {
            arrival = besideEnd(object, destination, up);
            if (arrival == null) return "The other end of this climb is unavailable.";
        }
        boolean ladder = isLadder(object) && verifySequence();
        Native950AchievementFaladorClimbs.climbing(player,object,arrival);
        if (ladder) player.useStairs(LADDER_SEQUENCE, arrival, 1, 2);
        else player.useStairs(-1, arrival, 0, 1);
        return null;
    }

    /** Never a sealed pocket: at least one cardinal neighbour of the arrival is a free floor tile. */
    private static boolean freeNeighbour(WorldTile tile) {
        int p = tile.getPlane(), x = tile.getX(), y = tile.getY();
        return World.isFloorFree(p, x + 1, y) || World.isFloorFree(p, x - 1, y) || World.isFloorFree(p, x, y + 1) || World.isFloorFree(p, x, y - 1);
    }

    /** A free tile beside the stack's end piece with a zero-length route to it, nearest first. */
    private static WorldTile besideEnd(WorldObject object, int plane, boolean up) {
        WorldObject end = overlappingEnd(object, plane, up);
        if (end == null) return null;
        int[] box = footprint(end);
        for (int radius = 1; radius <= 2; radius++)
            for (int x = box[0] - radius; x <= box[2] + radius; x++) for (int y = box[1] - radius; y <= box[3] + radius; y++) {
                if (x >= box[0] && x <= box[2] && y >= box[1] && y <= box[3]) continue;
                if (!World.isFloorFree(plane, x, y)) continue;
                if (com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, x, y, plane, 1,
                        new com.rs.game.route.strategy.ObjectStrategy(end), false) == 0 && !com.rs.game.route.RouteFinder.lastIsAlternative())
                    return new WorldTile(x, y, plane);
            }
        return null;
    }

    /** The stack piece on {@code plane}, found by walking the same links as {@link #stackEnd}. */
    private static WorldObject overlappingEnd(WorldObject object, int plane, boolean up) {
        int step = up ? 1 : -1;
        WorldObject current = object;
        for (int next = object.getPlane() + step; next >= 0 && next <= 3; next += step) {
            current = overlappingClimb(current, next, -step);
            if (current == null) return null;
            if (next == plane) return current;
        }
        return null;
    }

    /**
     * A staircase or ladder one plane up or down, at the tile the player is standing on. This is
     * the retail shape for building interiors and is what the 910 engine has always done; the
     * landmark staircases that jump somewhere else entirely are the curated set this class
     * deliberately leaves alone.
     */
    private static String climb(Player player, WorldObject object, boolean up) {
        int destination = player.getPlane() + (up ? 1 : -1);
        // A Climb-down at ground level is a trapdoor, a cave mouth or a cellar hatch: it does not go
        // to plane -1, it goes to a separate underground map area whose location the cache does not
        // record. Those belong to the curated destination set, not to this same-tile rule, so say so
        // rather than implying the object is broken.
        if (destination < 0)
            return "That passage leads underground, and its destination is not wired up yet.";
        if (destination > 3) return "You cannot go any higher.";
        // r6/worldnav: underground, a Climb-up with no table row used to land on plane+1 of the
        // dungeon whatever was there - for 289 placements nothing, the void. It is trusted only when
        // the plane above carries the other end of the passage.
        if (up && object.getY() >= UNDERGROUND_Y && !hasPartner(object, destination, true))
            return "That passage leads to the surface, and its destination is not wired up yet.";
        WorldTile arrival = new WorldTile(player.getX(), player.getY(), destination);
        // No destination-floor gate, deliberately. The first version refused unless
        // World.isFloorFree(arrival) held, and that was wrong twice over: isFloorFree also tests the
        // OBJ flag, so the tile an object sits on is NEVER "free" and a legitimate climb was refused
        // (the Lumbridge courtyard wall ladders 36768 could not be climbed at all), and above a
        // working staircase every candidate tile reads false as well. The alternative predicate,
        // isNotCliped, tests a blocked bit that is not populated in this map data and returns true
        // everywhere, so it would refuse nothing. With no predicate that actually answers "is there
        // a floor here", the honest choice is the one the 910 engine has shipped for years: trust
        // the object. An object that offers Climb-up is placed where the map has an upper floor.
        // Plane bounds are still enforced, so a climb can never leave 0..3.
        boolean ladder = isLadder(object);
        if (ladder && !verifySequence()) ladder = false; // fall back to a silent climb, never a wrong emote
        Native950AchievementFaladorClimbs.climbing(player,object,arrival);
        if (ladder) player.useStairs(LADDER_SEQUENCE, arrival, 1, 2);
        else player.useStairs(-1, arrival, 0, 1);
        return null;
    }

    /** Keeps the clicked object and origin across the native up/down choice. */
    private static String climbBoth(final Player player, final WorldObject object) {
        final WorldTile origin = new WorldTile(player);
        final WorldObject selected = new WorldObject(object);
        player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue() {
            @Override public void start() {
                sendOptionsDialogue("Which way would you like to climb?", "Climb up", "Climb down", "Cancel");
            }
            @Override public void run(int interfaceId, int componentId) {
                if (interfaceId != 1188 || (componentId != OPTION_1 && componentId != OPTION_2
                        && componentId != OPTION_3)) return;
                end();
                if (componentId == OPTION_3 || !player.isActive() || player.hasFinished()
                        || player.isDead() || player.isLocked() || !player.matches(origin)
                        || !Native950Mining.current(selected) || !Native950Mining.inReach(player, selected)) return;
                String refusal = climbChoice(player, selected, componentId == OPTION_1);
                if (refusal != null) player.sendMessage(refusal);
            }
            @Override public void finish() { }
        });
        return null;
    }

    /**
     * A dialogue choice has exactly the same destination and requirements as the matching
     * right-click option. Calling climb() directly here used to bypass the placement table:
     * Lumbridge's middle staircases could land on whichever tile the player approached from,
     * while selecting their explicit Climb-up/Climb-down options used the verified stair landing.
     * Bare Climb objects without directional options keep the existing generic behaviour.
     */
    private static String climbChoice(Player player, WorldObject object, boolean up) {
        ObjectDefinitions definitions = object.getDefinitions();
        if (definitions != null && definitions.options != null) {
            Kind wanted = up ? Kind.UP : Kind.DOWN;
            for (int index = 0; index < definitions.options.length && index < 5; index++) {
                if (climbKind(definitions.options[index]) == wanted)
                    return use(player, object, index + 1);
            }
        }
        return climb(player, object, up);
    }

    /**
     * Definition names the 910 {@code ObjectHandler} routes through {@code handleGate} rather than
     * {@code handleDoor}: the union of its two name-driven switches. Matching on the name rather
     * than on placement is deliberate - two ordinary doors that happen to sit side by side share a
     * rotation and a type, and handleGate would swing them as a pair.
     */
    static boolean isGate(WorldObject object) {
        String name = definitionName(object);
        return "gate".equalsIgnoreCase(name) || "gates".equalsIgnoreCase(name)
                || "large door".equalsIgnoreCase(name) || "metal door".equalsIgnoreCase(name);
    }

    /** A double door the cache names "Church door". Not a gate: ordinary adjacent doors stay single. */
    static boolean isChurchDoor(WorldObject object) {
        return "church door".equalsIgnoreCase(definitionName(object));
    }

    /**
     * Shut a church-door pair that is already open. The open leaves sit on the tiles the gate
     * swing moved them to; the closed leaves are the originals waiting out their minute timer.
     * Restoring those originals now makes the later timer a no-op, because the region treats a
     * second spawn of an object that is no longer in the removed list as already present.
     */
    static boolean closeChurchDoor(WorldObject open) {
        if (open == null || !isChurchDoor(open)) return false;
        com.rs.game.Region region = World.getRegion(open.getRegionId());
        java.util.List<WorldObject> spawned = new java.util.ArrayList<WorldObject>();
        for (WorldObject candidate : region.getSpawnedObjects())
            if (isChurchDoor(candidate) && near(candidate, open)) spawned.add(candidate);
        java.util.List<WorldObject> closed = new java.util.ArrayList<WorldObject>();
        for (WorldObject candidate : region.getRemovedOriginalObjects())
            if (isChurchDoor(candidate) && near(candidate, open)) closed.add(candidate);
        if (spawned.isEmpty() || closed.isEmpty()) return false;
        for (WorldObject leaf : spawned) World.removeObject(leaf);
        for (WorldObject leaf : closed) World.spawnObject(leaf);
        return true;
    }

    /** The opened leaf and its partner, and the closed originals they came from, stay within two tiles. */
    private static boolean near(WorldObject candidate, WorldObject open) {
        if (candidate == null || candidate.getPlane() != open.getPlane()) return false;
        int dx = Math.abs(candidate.getX() - open.getX()), dy = Math.abs(candidate.getY() - open.getY());
        return Math.max(dx, dy) <= 2;
    }

    private static String definitionName(WorldObject object) {
        ObjectDefinitions definitions = object == null ? null : object.getDefinitions();
        return definitions == null || definitions.name == null ? "" : definitions.name;
    }

    /** Ladders climb with an emote; staircases do not. The definition name is the retail tell. */
    private static boolean isLadder(WorldObject object) {
        return definitionName(object).toLowerCase().contains("ladder");
    }

    /** Verifies the climb emote is the definition this class was written against. */
    static synchronized boolean verifySequence() {
        if (verifiedSequence != null) return verifiedSequence;
        verifiedSequence = Boolean.FALSE;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) return verifiedSequence;
            byte[] raw = Cache.STORE.getIndexes()[20].getFile(LADDER_SEQUENCE >>> 7, LADDER_SEQUENCE & 0x7f);
            if (raw == null) return verifiedSequence;
            verifiedSequence = LADDER_SEQUENCE_SHA256.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw)));
        } catch (Exception unavailable) {
            verifiedSequence = Boolean.FALSE;
        }
        return verifiedSequence;
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}
