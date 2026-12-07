package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Table-driven passages: the exceptional doors, trapdoors, manholes, staircases, ladders, ropes and
 * cave mouths whose other end is NOT the player's own tile one plane up or down.
 *
 * <p>{@link Native950ObjectNavigation} handles the ordinary case by option name and needs no data.
 * Everything it could not answer - a {@code Climb-down} at ground level, an {@code Enter} whose
 * destination the cache does not store, a trapdoor that must be opened before it can be climbed, a
 * staircase whose two ends sit on different tiles - is answered here from
 * {@code resources/native950/object-navigation-950.tsv}. Every row in that file names one map
 * placement (id, type, rotation, tile, plane) and one option, and was validated against the
 * read-only 950 cache before it was written: the definition carries that name and option, the
 * object is placed at that tile in the 950 map, the arrival tile is a free floor tile at the arrival
 * plane and a free tile beside the object reaches it. The rows are keyed by PLACEMENT, not by id,
 * because one staircase definition is placed in many buildings and only one of them leads to the
 * Varrock palace roof. One placement and option may carry TWO rows when the passage is a two-ended
 * crossing - an object standing between two banks that are not otherwise connected, whose single
 * option leads one way from one bank and the other way from the other. Each side names its own bank
 * as its approach tile and the player's position picks the side; {@link Table#find(WorldObject,
 * String, Player)} states the rule and {@code NavigationValidate} proves, against the map, that the
 * two banks really are separate and really do arrive at each other.
 *
 * <p>Row kinds: {@code UP}/{@code DOWN}/{@code ENTER}/{@code EXIT} move the player to the arrival
 * tile with {@link Player#useStairs} (the ladder emote only where the name says ladder and the
 * pinned sequence verifies, exactly as the name-driven class does); {@code OPEN} swaps the closed
 * object for its opened variant for a minute through the same temporary spawn primitive
 * {@code ObjectHandler.handleDoor} uses, and {@code CLOSE} removes that spawned variant so the map
 * original returns. A row may carry an explicit approach tile: clipped ground decorations (type 22
 * trapdoors) route to the exact tile, which their own decoration flag blocks, so those rows tell the
 * router where to stand instead. A movement row may also carry a {@link Requirement}: the gate the
 * legacy handler for that site checked, or the gate the RS3 wiki states for that passage, so a
 * Slayer barrier, a Mining-guild ladder or a quest-locked dungeon mouth can be wired without its
 * gate being skipped. Only gates the engine can actually evaluate are accepted.
 *
 * <p>Priority is unchanged: this class is consulted from {@link Native950ObjectNavigation}, which
 * the router claims last, so every skill, quest and minigame owner keeps its objects. Within the
 * navigation class the table is consulted before the same-tile rule so that an explicit, validated
 * arrival always beats the generic guess. Every object id the table depends on is SHA-256 pinned in
 * {@code object-navigation-950.properties} together with the table itself, verified once per cache
 * by {@link #verifyCacheBindings()}.
 */
public final class Native950ObjectDestinations {

    static final String TABLE = "/native950/object-navigation-950.tsv";
    static final String PINS = "/native950/object-navigation-950.properties";
    static final int COLUMNS = 17;

    /** The 910 default for an opened door; the same minute is used for an opened trapdoor. */
    static final long OPEN_RESET_MILLIS = 60000L;

    /** Ladder climb emote, the one identity {@link Native950ObjectNavigation} pins. */
    private static final int LADDER_SEQUENCE = 828;

    /**
     * How far an explicit approach tile may sit from the row's own tile. This parser is cacheless
     * on purpose, so it cannot know the object's footprint; {@code NavigationValidate} enforces the
     * exact rule (free, and within two tiles of the footprint) against the map before a row ships,
     * and this wider bound is only the sanity limit that catches a corrupt row at load time. A cave
     * mouth five tiles across legitimately needs an approach further from its origin corner than a
     * trapdoor does.
     */
    static final int APPROACH_RADIUS = 8;

    /** Item definitions live in index 19, addressed group = id &gt;&gt;&gt; 8, file = id &amp; 255. */
    static final int ITEM_INDEX = 19, ITEM_SHIFT = 8;

    /** Quest definitions live in index 2, archive 35, file = the definition id, as the catalogue reads them. */
    static final int QUEST_INDEX = 2, QUEST_ARCHIVE = 35;

    private static Table table;
    private static Object verifiedStore;

    private Native950ObjectDestinations() { }

    enum Kind {
        UP, DOWN, ENTER, EXIT, OPEN, CLOSE;
        boolean movement() { return this != OPEN && this != CLOSE; }
    }

    /**
     * A gate the passage checks before it moves anybody: one or more terms joined by {@code +},
     * one of {@code skill:<name>:<level>} (the player's own BASE level),
     * {@code boostedskill:<name>:<level>} (the current visible level, for explicitly boostable gates),
     * {@code item:<id>:<count>} (held in the inventory, never consumed) or
     * {@code quest:<key>:<1|2>} (the quest's own state, 1 started and 2 complete, read from
     * {@link Native950QuestRegistry#status} by the catalogue key the 950 quest enum 2252 assigns).
     * Boostability belongs to the row: Mining Guild entrance ladders accept a temporary visible
     * Mining boost, while the Armadyl chasm requires unboosted Ranged. Unreviewed skill gates
     * retain their existing base-level requirement.
     *
     * <p>The quest term does not implement, start or advance any quest: it only reads the state the
     * quest owner already publishes, which is 0 for a quest this port neither implements nor maps to
     * a 910 quest. A retail area that is quest-locked therefore stays locked here instead of being
     * handed out for free, and opens by itself the day its quest is implemented. Nothing else is
     * accepted, so a gate the engine cannot evaluate - a controller, a varbit somebody else owns -
     * can never reach the runtime as a wired row that silently lets everybody through.
     */
    static final class Requirement {
        static final int SKILL = 0, ITEM = 1, QUEST = 2, BOOSTED_SKILL = 3;
        /** Quest states the term may demand, matching {@link Native950QuestRegistry#status}. */
        static final int QUEST_STARTED = 1, QUEST_COMPLETE = 2;
        static final Requirement NONE = new Requirement(new int[0], new int[0], new int[0]);

        private final int[] kinds;
        private final int[] ids;
        private final int[] amounts;

        private Requirement(int[] kinds, int[] ids, int[] amounts) {
            this.kinds = kinds; this.ids = ids; this.amounts = amounts;
        }

        static Requirement parse(String text, int number) {
            if (text == null || text.trim().isEmpty()) return NONE;
            String[] terms = text.trim().split("\\+");
            int[] kinds = new int[terms.length], ids = new int[terms.length], amounts = new int[terms.length];
            for (int i = 0; i < terms.length; i++) {
                String[] parts = terms[i].trim().split(":");
                if (parts.length != 3)
                    throw new IllegalArgumentException("line " + number + ": requirement '" + terms[i] + "' is not <kind>:<name>:<value>");
                if ("skill".equalsIgnoreCase(parts[0]) || "boostedskill".equalsIgnoreCase(parts[0])) {
                    Integer skill = Skills.NAME_TO_ID.get(parts[1].toLowerCase(Locale.ROOT));
                    if (skill == null)
                        throw new IllegalArgumentException("line " + number + ": unknown skill '" + parts[1] + "'");
                    kinds[i] = "boostedskill".equalsIgnoreCase(parts[0]) ? BOOSTED_SKILL : SKILL; ids[i] = skill;
                    amounts[i] = integer(parts[2], "requirement level", number, 1, Skills.getLevelCap(skill));
                } else if ("item".equalsIgnoreCase(parts[0])) {
                    kinds[i] = ITEM;
                    ids[i] = integer(parts[1], "requirement item", number, 1, (1 << 24) - 1);
                    amounts[i] = integer(parts[2], "requirement count", number, 1, 1000);
                } else if ("quest".equalsIgnoreCase(parts[0])) {
                    kinds[i] = QUEST;
                    ids[i] = integer(parts[1], "requirement quest key", number, 0, Native950QuestProgress.MAX_KEY);
                    amounts[i] = integer(parts[2], "requirement quest state", number, QUEST_STARTED, QUEST_COMPLETE);
                } else {
                    throw new IllegalArgumentException("line " + number + ": requirement kind '" + parts[0] + "' is not evaluable");
                }
            }
            return new Requirement(kinds, ids, amounts);
        }

        boolean any() { return kinds.length > 0; }

        /** Item ids this gate reads, so {@link #verifyCacheBindings()} can pin them. */
        void items(Set<Integer> into) {
            for (int i = 0; i < kinds.length; i++) if (kinds[i] == ITEM) into.add(ids[i]);
        }

        /** Quest catalogue keys this gate reads, so {@link #verifyCacheBindings()} can pin them. */
        void quests(Set<Integer> into) {
            for (int i = 0; i < kinds.length; i++) if (kinds[i] == QUEST) into.add(ids[i]);
        }

        /** The refusal message while the gate is unmet, or {@code null} once it is satisfied. */
        String unmet(Player player) {
            StringBuilder missing = new StringBuilder();
            for (int i = 0; i < kinds.length; i++) {
                if (kinds[i] == SKILL || kinds[i] == BOOSTED_SKILL) {
                    int level = kinds[i] == BOOSTED_SKILL ? player.getSkills().getLevel(ids[i]) : player.getSkills().getLevelForXp(ids[i]);
                    if (level >= amounts[i]) continue;
                    if (missing.length() > 0) missing.append(", ");
                    missing.append("level ").append(amounts[i]).append(' ').append(Skills.SKILL_NAME[ids[i]]);
                } else if (kinds[i] == QUEST) {
                    if (Native950QuestRegistry.status(player, ids[i]) >= amounts[i]) continue;
                    if (missing.length() > 0) missing.append(", ");
                    missing.append("to have ").append(amounts[i] == QUEST_COMPLETE ? "completed" : "started")
                            .append(" the ").append(questName(ids[i])).append(" quest");
                } else {
                    if (player.getInventory().containsItem(ids[i], amounts[i])) continue;
                    if (missing.length() > 0) missing.append(", ");
                    String name = itemName(ids[i]);
                    if (amounts[i] == 1) missing.append("a ").append(name.toLowerCase(Locale.ROOT));
                    else missing.append(amounts[i]).append(' ').append(name.toLowerCase(Locale.ROOT));
                }
            }
            return missing.length() == 0 ? null : "You need " + missing + " to use this passage.";
        }

        private static String itemName(int id) {
            try {
                ItemDefinitions definitions = ItemDefinitions.getItemDefinitions(id);
                if (definitions != null && definitions.getName() != null) return definitions.getName();
            } catch (Throwable unreadable) { /* fall through to the id */ }
            return "item " + id;
        }

        private static String questName(int key) {
            try {
                Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(key);
                if (quest != null && quest.name != null && !quest.name.isEmpty()) return quest.name;
            } catch (Throwable unreadable) { /* fall through to the key */ }
            return "quest " + key;
        }

        @Override
        public String toString() {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < kinds.length; i++) {
                if (i > 0) out.append('+');
                if (kinds[i] == SKILL || kinds[i] == BOOSTED_SKILL)
                    out.append(kinds[i] == BOOSTED_SKILL ? "boostedskill:" : "skill:")
                            .append(Skills.SKILL_NAME[ids[i]].toLowerCase(Locale.ROOT)).append(':').append(amounts[i]);
                else if (kinds[i] == QUEST) out.append("quest:").append(ids[i]).append(':').append(amounts[i]);
                else out.append("item:").append(ids[i]).append(':').append(amounts[i]);
            }
            return out.toString();
        }
    }

    /** One validated placement + option. */
    static final class Row {
        final int id, type, rotation, x, y, plane, destX, destY, destPlane, replace, approachX, approachY;
        final String name, option, source;
        final Kind kind;
        final Requirement requirement;

        Row(int id, String name, int type, int rotation, int x, int y, int plane, String option, Kind kind,
                int destX, int destY, int destPlane, int replace, int approachX, int approachY,
                Requirement requirement, String source) {
            this.id = id; this.name = name; this.type = type; this.rotation = rotation; this.x = x; this.y = y;
            this.plane = plane; this.option = option; this.kind = kind; this.destX = destX; this.destY = destY;
            this.destPlane = destPlane; this.replace = replace; this.approachX = approachX; this.approachY = approachY;
            this.requirement = requirement; this.source = source;
        }

        boolean placed(WorldObject object) {
            return placedAt(object) && object.getId() == id;
        }

        /** The same placement, ignoring the id: a transform state is a different id at the same slot. */
        boolean placedAt(WorldObject object) {
            return object != null && object.getType() == type && object.getRotation() == rotation
                    && object.getX() == x && object.getY() == y && object.getPlane() == plane;
        }

        boolean hasApproach() { return approachX >= 0; }

        WorldTile approach() { return hasApproach() ? new WorldTile(approachX, approachY, plane) : null; }

        WorldTile destination() { return kind.movement() ? new WorldTile(destX, destY, destPlane) : null; }

        /** The placement and option this row answers; two crossing rows share it. */
        String placementKey() { return id + "/" + x + "/" + y + "/" + plane + "/" + option.toLowerCase(Locale.ROOT); }

        /** The row's identity: the same placement and option on two different sides are two rows. */
        String key() { return placementKey() + "/" + approachX + "," + approachY; }

        /** How far the player stands from this row's own side of the object. */
        int sideDistance(Player player) {
            if (player == null || !hasApproach()) return 0;
            return Math.max(Math.abs(player.getX() - approachX), Math.abs(player.getY() - approachY));
        }
    }

    /** Rows indexed by tile; a tile holds at most a handful of rows (one object, up to five options). */
    static final class Table {
        private final Map<Long, List<Row>> byTile = new HashMap<Long, List<Row>>();
        private final List<Row> rows = new ArrayList<Row>();

        void add(Row row) {
            rows.add(row);
            List<Row> here = byTile.get(tileKey(row.x, row.y, row.plane));
            if (here == null) { here = new ArrayList<Row>(); byTile.put(tileKey(row.x, row.y, row.plane), here); }
            here.add(row);
        }

        Row find(WorldObject object, String option) { return find(object, option, null); }

        /**
         * The row for this placement and option. A two-ended crossing - the God Wars Dungeon deep
         * chasm, whose {@code Cross} leads into Armadyl's Eyrie from the north bank and back out of
         * it from the south - is TWO rows on one placement, each naming the bank it starts from as
         * its approach tile. The player's own position picks the side: the row whose approach tile
         * is nearest wins, which is the same tile {@link #approach} then walks them to and the same
         * tile {@link #reachable} then insists they stand on, so the three agree by construction.
         * With no player (a claim test, a cacheless probe) the first row is returned, exactly as
         * before crossings existed.
         */
        Row find(WorldObject object, String option, Player player) {
            if (object == null || option == null) return null;
            List<Row> here = byTile.get(tileKey(object.getX(), object.getY(), object.getPlane()));
            if (here == null) return null;
            Row best = null;
            int nearest = Integer.MAX_VALUE;
            for (Row row : here) {
                if (!row.placed(object) || !row.option.equalsIgnoreCase(option)) continue;
                if (player == null) return row;
                int distance = row.sideDistance(player);
                if (best == null || distance < nearest) { best = row; nearest = distance; }
            }
            return best;
        }

        /**
         * The row for a transform state: the map holds an option-less base definition and the client
         * sends the id of the child the player's own variable selects, so the row names the CHILD at
         * the base's placement. Cacheless: the caller has already read the child's definition.
         */
        Row findTransform(WorldObject object, int childId, String option) {
            if (object == null || option == null) return null;
            List<Row> here = byTile.get(tileKey(object.getX(), object.getY(), object.getPlane()));
            if (here == null) return null;
            for (Row row : here)
                if (row.id == childId && row.placedAt(object) && row.option.equalsIgnoreCase(option)) return row;
            return null;
        }

        /** Whether any row at this placement names {@code childId}, for the router's id resolution. */
        boolean hasTransform(WorldObject object, int childId) {
            if (object == null) return false;
            List<Row> here = byTile.get(tileKey(object.getX(), object.getY(), object.getPlane()));
            if (here == null) return false;
            for (Row row : here) if (row.id == childId && row.placedAt(object)) return true;
            return false;
        }

        List<Row> rows() { return Collections.unmodifiableList(rows); }

        int size() { return rows.size(); }
    }

    static long tileKey(int x, int y, int plane) { return ((long) plane << 32) | ((long) x << 16) | (y & 0xffffL); }

    /**
     * Parses the tab-separated table. Cacheless and strict: a malformed line is a build defect, not
     * something to skip at runtime, so every violation throws with its line number.
     */
    static Table parse(BufferedReader in) throws IOException {
        Table parsed = new Table();
        Set<String> keys = new HashSet<String>();
        Map<String, Row> sides = new HashMap<String, Row>();
        String line; int number = 0;
        while ((line = in.readLine()) != null) {
            number++;
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length != COLUMNS)
                throw new IllegalArgumentException("line " + number + ": expected " + COLUMNS + " columns, found " + c.length);
            Row row = row(c, number);
            if (!keys.add(row.key())) throw new IllegalArgumentException("line " + number + ": duplicate row " + row.key());
            Row other = sides.get(row.placementKey());
            if (other != null) crossing(other, row, number); else sides.put(row.placementKey(), row);
            parsed.add(row);
        }
        return parsed;
    }

    /**
     * Two rows on one placement and option are only legal as the two sides of a crossing, and only
     * when the side a player is on is unmistakable: both rows must name an explicit approach tile,
     * the two approaches must be at least {@link #SIDE_SEPARATION} apart so "nearest approach" can
     * never be a coin toss, and each side must be a movement row that arrives at the other side's
     * approach - which is what makes it one crossing rather than two unrelated destinations.
     */
    static final int SIDE_SEPARATION = 3;

    private static void crossing(Row first, Row second, int number) {
        if (!first.hasApproach() || !second.hasApproach())
            throw new IllegalArgumentException("line " + number + ": two rows share placement " + second.placementKey()
                    + " but do not both name an approach tile");
        int apart = Math.max(Math.abs(first.approachX - second.approachX), Math.abs(first.approachY - second.approachY));
        if (apart < SIDE_SEPARATION)
            throw new IllegalArgumentException("line " + number + ": the two sides of " + second.placementKey()
                    + " are only " + apart + " tiles apart");
        if (!first.kind.movement() || !second.kind.movement())
            throw new IllegalArgumentException("line " + number + ": a crossing side is not a movement row");
        if (first.destX != second.approachX || first.destY != second.approachY || first.destPlane != second.plane
                || second.destX != first.approachX || second.destY != first.approachY || second.destPlane != first.plane)
            throw new IllegalArgumentException("line " + number + ": the two sides of " + second.placementKey()
                    + " do not arrive at each other");
    }

    private static Row row(String[] c, int number) {
        int id = integer(c[0], "id", number, 1, (1 << 24) - 1);
        String name = c[1].trim();
        if (name.isEmpty()) throw new IllegalArgumentException("line " + number + ": empty name");
        int type = integer(c[2], "type", number, 0, 22), rotation = integer(c[3], "rotation", number, 0, 3);
        int x = integer(c[4], "x", number, 0, 16383), y = integer(c[5], "y", number, 0, 16383), plane = integer(c[6], "plane", number, 0, 3);
        String option = c[7].trim();
        if (option.isEmpty()) throw new IllegalArgumentException("line " + number + ": empty option");
        Kind kind;
        try { kind = Kind.valueOf(c[8].trim()); } catch (IllegalArgumentException bad) {
            throw new IllegalArgumentException("line " + number + ": unknown kind " + c[8].trim());
        }
        int destX = -1, destY = -1, destPlane = -1, replace = -1;
        if (kind.movement()) {
            destX = integer(c[9], "destX", number, 0, 16383); destY = integer(c[10], "destY", number, 0, 16383);
            destPlane = integer(c[11], "destPlane", number, 0, 3);
            if (!c[12].trim().isEmpty()) throw new IllegalArgumentException("line " + number + ": movement row carries a replace id");
            if (destX == x && destY == y && destPlane == plane) throw new IllegalArgumentException("line " + number + ": destination is the object tile");
        } else {
            if (!c[9].trim().isEmpty() || !c[10].trim().isEmpty() || !c[11].trim().isEmpty())
                throw new IllegalArgumentException("line " + number + ": open/close row carries a destination");
            replace = integer(c[12], "replace", number, 1, (1 << 24) - 1);
        }
        int approachX = -1, approachY = -1;
        boolean ax = !c[13].trim().isEmpty(), ay = !c[14].trim().isEmpty();
        if (ax != ay) throw new IllegalArgumentException("line " + number + ": approach needs both coordinates");
        if (ax) {
            approachX = integer(c[13], "approachX", number, 0, 16383); approachY = integer(c[14], "approachY", number, 0, 16383);
            if (Math.abs(approachX - x) > APPROACH_RADIUS || Math.abs(approachY - y) > APPROACH_RADIUS)
                throw new IllegalArgumentException("line " + number + ": approach is not beside the object");
        }
        Requirement requirement = Requirement.parse(c[15], number);
        if (requirement.any() && !kind.movement())
            throw new IllegalArgumentException("line " + number + ": an open/close row carries no requirement");
        return new Row(id, name, type, rotation, x, y, plane, option, kind, destX, destY, destPlane, replace, approachX, approachY, requirement, c[16].trim());
    }

    private static int integer(String text, String column, int number, int min, int max) {
        int value;
        try { value = Integer.parseInt(text.trim()); } catch (NumberFormatException bad) {
            throw new IllegalArgumentException("line " + number + ": " + column + " is not a number: '" + text + "'");
        }
        if (value < min || value > max)
            throw new IllegalArgumentException("line " + number + ": " + column + " " + value + " outside " + min + ".." + max);
        return value;
    }

    static synchronized Table table() {
        if (table != null) return table;
        try (InputStream in = Native950ObjectDestinations.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing " + TABLE);
            table = parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (IOException unreadable) {
            throw new IllegalStateException("Unreadable " + TABLE, unreadable);
        }
        return table;
    }

    /** The row for this placement and option, or null. Pure: safe to call from the claim predicate. */
    static Row row(WorldObject object, int option) { return row(object, option, null); }

    /**
     * The row for this placement and option as it applies to THIS player: identical to
     * {@link #row(WorldObject, int)} everywhere except a two-ended crossing, where the player's own
     * bank selects the side.
     */
    static Row row(WorldObject object, int option, Player player) {
        if (object == null || option < 1 || option > 5) return null;
        ObjectDefinitions definitions = object.getDefinitions();
        if (definitions == null) return null;
        String name = optionName(definitions, option);
        if (name != null) {
            Row row = table().find(object, name, player);
            if (row != null) return row;
        }
        // Varbit/varp states: the map holds an option-less base whose transform children carry the
        // option, and the client sends the child's id. The table names the child at this placement.
        if (definitions.transforms == null) return null;
        for (int child : definitions.transforms) {
            if (child <= 0) continue;
            ObjectDefinitions state;
            try { state = ObjectDefinitions.getObjectDefinitions(child); } catch (Throwable unreadable) { continue; }
            String childOption = optionName(state, option);
            if (childOption == null) continue;
            Row row = table().findTransform(object, child, childOption);
            if (row != null) return row;
        }
        return null;
    }

    private static String optionName(ObjectDefinitions definitions, int option) {
        if (definitions == null || definitions.options == null || option > definitions.options.length) return null;
        String name = definitions.options[option - 1];
        return name == null || name.isEmpty() || "null".equals(name) ? null : name;
    }

    public static boolean accepts(WorldObject object, int option) { return row(object, option) != null; }

    /**
     * Lets the router resolve a clicked transform-state id back to the map object that carries it,
     * the way {@code Native950Canoes} and the farming patches already do. Only ids the table names
     * at that exact placement are accepted, so this widens nothing the table has not validated.
     */
    public static boolean matches(WorldObject object, int id, Player player) {
        if (object == null || object.getId() == id) return false;
        ObjectDefinitions definitions = object.getDefinitions();
        if (definitions == null || definitions.transforms == null) return false;
        for (int child : definitions.transforms) if (child == id) return table().hasTransform(object, id);
        return false;
    }

    /** Explicit approach tile for the router's {@code FixedTileStrategy}, or null to route normally. */
    public static WorldTile approach(WorldObject object, int option) { return approach(null, object, option); }

    /**
     * The same, for a player: a two-ended crossing walks the player to the bank they are already on
     * rather than round to the far one, which for the God Wars Dungeon chasm is not merely nicer -
     * the far bank is unreachable on foot, so routing to it would refuse the click outright.
     */
    public static WorldTile approach(Player player, WorldObject object, int option) {
        Row row = row(object, option, player);
        return row == null ? null : row.approach();
    }

    /**
     * Performs the passage. The router has already walked the player in and confirmed the object is
     * the one that was clicked; the same facts are re-checked here so a direct call proves nothing
     * the router would not have proved.
     *
     * @return a refusal message, or {@code null} when the movement or swap was started
     */
    public static String use(Player player, WorldObject object, int option) {
        Row row = row(object, option, player);
        if (row == null) return "That passage is unavailable.";
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead())
            return "That passage is unavailable.";
        if (player.isLocked()) return "You cannot do that right now.";
        if (player.getPlane() != object.getPlane() || !Native950Mining.current(object)) return "That passage is unavailable.";
        if (!reachable(player, object, row)) return "Stand beside the passage before using it.";
        String unmet = row.requirement.unmet(player);
        if (unmet != null) return unmet;
        verifyCacheBindings();
        switch (row.kind) {
            case OPEN: return open(player, object, row);
            case CLOSE: return close(object);
            default: return travel(player, object, row);
        }
    }

    private static boolean reachable(Player player, WorldObject object, Row row) {
        if (player.hasWalkSteps()) return false;
        if (row.hasApproach()) return player.matches(row.approach());
        return RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(),
                player.getSize(), new ObjectStrategy(object), false) == 0 && !RouteFinder.lastIsAlternative();
    }

    private static String travel(Player player, WorldObject object, Row row) {
        WorldTile target = row.destination();
        World.getRegion(target.getRegionId(), true);
        if (!World.isFloorFree(target.getPlane(), target.getX(), target.getY(), 1))
            return "The other end of this passage is unavailable.";
        boolean ladder = (row.kind == Kind.UP || row.kind == Kind.DOWN)
                && row.name.toLowerCase(Locale.ROOT).contains("ladder") && Native950ObjectNavigation.verifySequence();
        Native950AchievementFaladorClimbs.climbing(player,object,target);
        Native950LeaguesDraynor.climbed(player, target);
        if (ladder) player.useStairs(LADDER_SEQUENCE, target, 1, 2);
        else player.useStairs(-1, target, 0, 1);
        return null;
    }

    private static String open(Player player, WorldObject object, Row row) {
        if (World.isSpawnedObject(object)) return "It is already open.";
        WorldObject opened = new WorldObject(row.replace, object.getType(), object.getRotation(), object.getX(), object.getY(), object.getPlane());
        player.faceObject(object);
        World.spawnObjectTemporary(opened, OPEN_RESET_MILLIS);
        return null;
    }

    private static String close(WorldObject object) {
        if (!World.isSpawnedObject(object)) return "It is already closed.";
        World.removeObject(object);
        return null;
    }

    /** Verifies the table and every object definition it depends on against the selected cache. */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore != null && verifiedStore == Cache.STORE) return;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Read-only 950 cache required");
        try {
            Properties pins = new Properties();
            try (InputStream in = Native950ObjectDestinations.class.getResourceAsStream(PINS)) {
                if (in == null) throw new IllegalStateException("Missing " + PINS);
                pins.load(in);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String expected = pins.getProperty("table.sha256");
            if (expected == null || !expected.equals(hex(digest.digest(tableBytes()))))
                throw new IllegalStateException("Object navigation table changed");
            Table rows = table();
            Set<Integer> ids = new TreeSet<Integer>();
            for (Row row : rows.rows()) { ids.add(row.id); if (row.replace > 0) ids.add(row.replace); }
            for (int id : ids)
                if (pins.getProperty("object." + id) == null) throw new IllegalStateException("Unpinned navigation object " + id);
            // Verify EVERY pinned definition, not only the ids the rows name: the pin file also holds
            // the map originals a row sits on (an opened trapdoor's closed variant, the option-less
            // transform base of a varbit-state entrance), and those matter just as much.
            for (String key : pins.stringPropertyNames()) {
                if (!key.startsWith("object.")) continue;
                int id = Integer.parseInt(key.substring("object.".length()));
                byte[] raw = Cache.STORE.getIndexes()[16].getFile(id >>> 8, id & 255);
                if (raw == null || !pins.getProperty(key).equals(hex(digest.digest(raw))))
                    throw new IllegalStateException("Navigation object definition changed: " + id);
            }
            Set<Integer> items = new TreeSet<Integer>();
            for (Row row : rows.rows()) row.requirement.items(items);
            for (int id : items) {
                String pin = pins.getProperty("item." + id);
                if (pin == null) throw new IllegalStateException("Unpinned navigation requirement item " + id);
                byte[] raw = Cache.STORE.getIndexes()[ITEM_INDEX].getFile(id >>> ITEM_SHIFT, id & ((1 << ITEM_SHIFT) - 1));
                if (raw == null || !pin.equals(hex(digest.digest(raw))))
                    throw new IllegalStateException("Navigation requirement item changed: " + id);
            }
            // A quest gate names a catalogue key, so the quest definition the key resolves to is
            // pinned exactly like an object or an item: index 2, archive 35, file = definition id.
            // Native950QuestCatalog.get re-checks the key/identity pairing against the cache enum.
            Set<Integer> quests = new TreeSet<Integer>();
            for (Row row : rows.rows()) row.requirement.quests(quests);
            for (int key : quests) {
                String pin = pins.getProperty("quest." + key);
                if (pin == null) throw new IllegalStateException("Unpinned navigation requirement quest " + key);
                Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(key);
                if (quest == null) throw new IllegalStateException("Navigation requirement quest key absent: " + key);
                byte[] raw = Cache.STORE.getIndexes()[QUEST_INDEX].getFile(QUEST_ARCHIVE, quest.id);
                if (raw == null || !pin.equals(hex(digest.digest(raw))))
                    throw new IllegalStateException("Navigation requirement quest changed: " + key);
            }
            for (Row row : rows.rows()) {
                ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(row.id);
                if (definitions == null || definitions.name == null || !definitions.name.equalsIgnoreCase(row.name))
                    throw new IllegalStateException("Navigation object name changed: " + row.id);
                boolean present = false;
                if (definitions.options != null) for (String o : definitions.options) if (o != null && o.equalsIgnoreCase(row.option)) present = true;
                if (!present) throw new IllegalStateException("Navigation option changed: " + row.id + " " + row.option);
            }
            verifiedStore = Cache.STORE;
        } catch (IOException | NoSuchAlgorithmException failure) {
            throw new IllegalStateException("Object navigation cache verification failed", failure);
        }
    }

    /** The table's bytes with carriage returns dropped, so a line-ending conversion cannot fail the pin. */
    static byte[] tableBytes() throws IOException {
        try (InputStream in = Native950ObjectDestinations.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing " + TABLE);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192]; int read;
            while ((read = in.read(buffer)) > 0) for (int i = 0; i < read; i++) if (buffer[i] != '\r') out.write(buffer[i]);
            return out.toByteArray();
        }
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}
