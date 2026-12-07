package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.item.Item;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The fourth-pass Hunter tables: one row per catchable creature
 * ({@code resources/native950/hunter-creatures-950.tsv}) and one row per trap kind
 * ({@code resources/native950/hunter-traps-950.tsv}).
 *
 * <p>Nothing here reaches the world. The tables are pure data, loaded once, validated
 * against {@link Native950HunterAssets} pins on first use, and read by
 * {@link Native950HunterTraps} and {@link Native950Falconry}.
 */
public final class Native950HunterCreatures {

    /** How a creature is taken. Item traps are laid on a floor tile; anchored ones are built on scenery. */
    public enum Trap {
        SNARE(true), BOX(true), DEADFALL(false), NET(false), FALCONRY(false), TORTLE(true), // TORTLE: big8 arc (tortle trap)
        MARASAMAW(true), // BIG8P2 dnd: marasamaw plant (jadinkos on Anachronia; Jadinko hunting D&D)
        MAGIC_BOX(true), RABBIT_SNARE(true); // SKILLS11 hunter: magic box (imps), rabbit snare (flushed white rabbits)
        private final boolean item;
        Trap(boolean item) { this.item = item; }
        /** True when the trap is carried in the backpack and laid on a free floor tile. */
        public boolean isItem() { return item; }
        /** Retail allows only one deadfall at a time; every other trap uses the level table. */
        public boolean single() { return this == DEADFALL; }
    }

    /** One reward line: a fixed item and the inclusive quantity range the wiki publishes. */
    public static final class Reward {
        public final int id, min, max;
        Reward(int id, int min, int max) { this.id = id; this.min = min; this.max = max; }
        public Item roll(java.util.function.IntUnaryOperator rolls) {
            return new Item(id, min >= max ? min : min + rolls.applyAsInt(max - min + 1));
        }
    }

    /** One catchable creature. */
    public static final class Row {
        public final String name;
        public final int[] npcIds;
        public final Trap trap;
        public final int level, summoning, multiAgility, bait, caught;
        public final double xp;
        public final boolean baitRequired;
        public final List<Reward> rewards;
        Row(String name, int[] npcIds, Trap trap, int level, double xp, int summoning, int multiAgility,
            int bait, boolean baitRequired, int caught, List<Reward> rewards) {
            this.name = name; this.npcIds = npcIds; this.trap = trap; this.level = level; this.xp = xp;
            this.summoning = summoning; this.multiAgility = multiAgility; this.bait = bait;
            this.baitRequired = baitRequired; this.caught = caught; this.rewards = rewards;
        }
        public int[] npcIds() { return npcIds.clone(); }
    }

    /** One trap kind's object morphs. Item traps have one row; anchored traps one row per anchor. */
    public static final class TrapDef {
        public final Trap trap;
        public final int anchor, trapItem, laid, failed, caught, layAnim, takeAnim;
        TrapDef(Trap trap, int anchor, int trapItem, int laid, int failed, int caught, int layAnim, int takeAnim) {
            this.trap = trap; this.anchor = anchor; this.trapItem = trapItem; this.laid = laid;
            this.failed = failed; this.caught = caught; this.layAnim = layAnim; this.takeAnim = takeAnim;
        }
    }

    private static final List<Row> ROWS = loadCreatures();
    private static final List<TrapDef> TRAPS = loadTraps();
    private static final Map<Integer, Row> BY_NPC = indexByNpc();

    private Native950HunterCreatures() { }

    public static List<Row> rows() { return ROWS; }
    public static List<TrapDef> traps() { return TRAPS; }

    public static Row forNpc(int npcId) { return BY_NPC.get(Integer.valueOf(npcId)); }

    /** Penguins share an actor across three hunting methods. */
    public static Row forNpc(int npcId, Trap trap) {
        Row row = forNpc(npcId);
        if (Native950HunterPenguins.is(row)) return Native950HunterPenguins.row(trap);
        return row != null && row.trap == trap ? row : null;
    }

    /** The trap definition an item trap uses, or null when that item is not a trap. */
    public static TrapDef forTrapItem(int itemId) {
        if (itemId <= 0) return null;
        for (TrapDef def : TRAPS) if (def.trapItem == itemId) return def;
        return null;
    }

    /** The trap definition anchored on this world object, or null when it is not an anchor. */
    public static TrapDef forAnchor(int objectId) {
        for (TrapDef def : TRAPS) if (def.anchor != 0 && def.anchor == objectId) return def;
        return null;
    }

    /** Every trap definition of a kind (deadfall and net trapping have several anchors). */
    public static List<TrapDef> forTrap(Trap trap) {
        List<TrapDef> out = new ArrayList<TrapDef>();
        for (TrapDef def : TRAPS) if (def.trap == trap) out.add(def);
        return out;
    }

    /**
     * Wiki "Multiple traps": 1->2, 30->3, 60->4, 80->5 laid traps at once, and exactly one
     * deadfall whatever the level (Hunter#Multiple traps). The Volcanic trapper outfit's
     * extra trap is a reward-shop item this port does not bind, so it is not applied.
     */
    public static int maximumTraps(Trap trap, int hunterLevel) {
        if (trap == null || trap.single()) return 1;
        if (hunterLevel >= 80) return 5;
        if (hunterLevel >= 60) return 4;
        if (hunterLevel >= 30) return 3;
        return 2;
    }

    /** Every creature row a trap of this kind can catch, lowest level first. */
    public static List<Row> catchableBy(Trap trap) {
        List<Row> out = new ArrayList<Row>();
        for (Row row : ROWS) if (row.trap == trap) out.add(row);
        if (trap == Trap.BOX || trap == Trap.DEADFALL) out.add(Native950HunterPenguins.row(trap));
        return out;
    }

    /**
     * Identity gate. A row is only offered when every id it names still hashes to its pin
     * and the caught morph really carries the Check option the client will send.
     */
    public static boolean supported(Row row) {
        if (row == null) return false;
        for (int npcId : row.npcIds) if (!Native950HunterAssets.verified("npc", npcId)) return false;
        if (row.bait != 0 && !Native950HunterAssets.item(row.bait)) return false;
        for (Reward reward : row.rewards) if (!Native950HunterAssets.item(reward.id)) return false;
        if (row.caught != -1 && !checkable(row.caught)) return false;
        return true;
    }

    /** True when the object id is pinned and its 950 menu really publishes Check in slot 1. */
    public static boolean checkable(int objectId) {
        if (!Native950HunterAssets.verified("object", objectId)) return false;
        try {
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(objectId);
            return definition != null && definition.options != null && definition.options.length > 0
                    && ("Check".equalsIgnoreCase(definition.options[0])
                    || "Retrieve".equalsIgnoreCase(definition.options[0])); // SKILLS11 hunter: a caught magic box is "Retrieve"d
        } catch (RuntimeException unavailable) { return false; }
    }

    /**
     * True when a failed-trap morph still gives the player a way to take it down. The two
     * collapsed deadfall morphs (objects 19219 and 28938) carry no menu at all in 950, so a
     * failed deadfall must put its boulder back rather than strand the player's only trap.
     */
    public static boolean clearable(int objectId) {
        if (!Native950HunterAssets.verified("object", objectId)) return false;
        try {
            ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(objectId);
            if (definition == null || definition.options == null) return false;
            for (String option : definition.options)
                if ("Reset".equalsIgnoreCase(option) || "Rebuild".equalsIgnoreCase(option)
                        || "Dismantle".equalsIgnoreCase(option) || "Deactivate".equalsIgnoreCase(option)) return true; // SKILLS11 hunter: magic box
            return false;
        } catch (RuntimeException unavailable) { return false; }
    }

    public static boolean supported(TrapDef def) {
        if (def == null) return false;
        if (def.trapItem != 0 && !Native950HunterAssets.item(def.trapItem)) return false;
        if (def.anchor != 0 && !Native950HunterAssets.verified("object", def.anchor)) return false;
        if (!Native950HunterAssets.verified("object", def.laid) || !Native950HunterAssets.verified("object", def.failed))
            return false;
        if (def.caught != -1 && !checkable(def.caught)) return false;
        return Native950HunterAssets.verified("sequence", def.layAnim)
                && Native950HunterAssets.verified("sequence", def.takeAnim);
    }

    private static Map<Integer, Row> indexByNpc() {
        Map<Integer, Row> map = new LinkedHashMap<Integer, Row>();
        for (Row row : ROWS) for (int id : row.npcIds) map.put(Integer.valueOf(id), row);
        return Collections.unmodifiableMap(map);
    }

    private static List<Row> loadCreatures() {
        List<Row> rows = new ArrayList<Row>();
        for (String[] cells : read("/native950/hunter-creatures-950.tsv", 11)) {
            List<Reward> rewards = new ArrayList<Reward>();
            for (String piece : "-".equals(cells[10]) ? new String[0] : cells[10].split(";")) { // SKILLS15 hunter: "-" = no guaranteed reward (yellow salamander)
                String[] parts = piece.split(":");
                if (parts.length != 3) throw new IllegalStateException("Bad Hunter reward: " + piece);
                int id = Integer.parseInt(parts[0]), min = Integer.parseInt(parts[1]), max = Integer.parseInt(parts[2]);
                if (id < 1 || min < 1 || max < min || max > 1000) throw new IllegalStateException("Bad Hunter reward: " + piece);
                rewards.add(new Reward(id, min, max));
            }
            String[] idText = "-".equals(cells[1]) ? new String[0] : cells[1].split(","); // SKILLS11 hunter: "-" = no NPC (flushed rabbit)
            int[] npcIds = new int[idText.length];
            for (int i = 0; i < npcIds.length; i++) npcIds[i] = Integer.parseInt(idText[i].trim());
            int level = Integer.parseInt(cells[3]);
            double xp = Double.parseDouble(cells[4]);
            if (level < 1 || level > 120 || xp <= 0 || xp > 10000) throw new IllegalStateException("Bad Hunter row: " + cells[0]);
            rows.add(new Row(cells[0], npcIds, Trap.valueOf(cells[2]), level, xp,
                    Integer.parseInt(cells[5]), Integer.parseInt(cells[6]), Integer.parseInt(cells[7]),
                    "1".equals(cells[8]), Integer.parseInt(cells[9]), Collections.unmodifiableList(rewards)));
        }
        return Collections.unmodifiableList(rows);
    }

    private static List<TrapDef> loadTraps() {
        List<TrapDef> traps = new ArrayList<TrapDef>();
        for (String resource : new String[]{"/native950/hunter-traps-950.tsv", "/native950/hunter-skills15-traps-950.tsv"}) for (String[] cells : read(resource, 8)) // SKILLS15 hunter: the pass rows (rockodile) have their own table
            traps.add(new TrapDef(Trap.valueOf(cells[0]), Integer.parseInt(cells[1]), Integer.parseInt(cells[2]),
                    Integer.parseInt(cells[3]), Integer.parseInt(cells[4]), Integer.parseInt(cells[5]),
                    Integer.parseInt(cells[6]), Integer.parseInt(cells[7])));
        return Collections.unmodifiableList(traps);
    }

    /** Reads a '#'-commented, tab-separated resource and drops its single header row. */
    private static List<String[]> read(String resource, int columns) {
        List<String[]> out = new ArrayList<String[]>();
        try (InputStream in = Native950HunterCreatures.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing 950 Hunter table " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            boolean header = true;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                // Tolerate a CRLF copy of the table: a trailing CR would otherwise land in the
                // last cell and break its Integer.parseInt.
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                if (header) { header = false; continue; }
                String[] cells = line.split("\t", -1);
                if (cells.length != columns) throw new IllegalStateException("Bad row in " + resource + ": " + line);
                out.add(cells);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        if (out.isEmpty()) throw new IllegalStateException("Empty 950 Hunter table " + resource);
        return out;
    }
}
