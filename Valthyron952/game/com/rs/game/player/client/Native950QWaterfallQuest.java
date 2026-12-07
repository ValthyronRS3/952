package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Waterfall Quest (catalogue key 50, definition 93): RS3 wiki <a href="https://runescape.wiki/w/Waterfall_Quest">Waterfall
 * Quest</a>, <a href="https://runescape.wiki/w/Waterfall_Quest/Quick_guide">Waterfall Quest/Quick guide</a> and
 * <a href="https://runescape.wiki/w/Transcript:Waterfall_Quest">Transcript:Waterfall Quest</a>, read 3 Oct 2026, with the
 * pages Glarial's Tomb (restricted items), Glarial's tombstone (its transcript), Book on Baxtorian (its transcript),
 * Chalice of Eternity, Statue of Glarial, Map:Gnome Village Dungeon, Map:Waterfall Dungeon and Map:Glarial's Tomb.
 *
 * <p><b>Stages</b> are varp 2353's own values: the definition's var row is {started 1, completed 10}; the cache attaches
 * no multi-NPC or multiloc to varp 2353 (understand/quest-morphs.json: 0 morphs), so the intermediate values are chosen
 * monotonic inside [1, 10], one per Quick-guide milestone (see {@link #STARTED}..{@link #COMPLETE}). The only sub-state
 * is the 18 runes on the six pillars ({@link #CHAMBER}'s flag bits 0-17: pillar {@code i}, rune {@code r} = bit
 * {@code 3i + r}); every other step is an item the player carries.
 *
 * <p><b>World.</b> The 950 map holds two copies of the Gnome Village Dungeon (the RS3 one, wiki mapID 363, at
 * 2577-2617,4435-4464, and an older copy at 2509-2553,9555-9584, mapID 502) and two final chambers in the Waterfall
 * Dungeon (the current one at 2561-2570,9903-9917, wiki pins "Chalice of Eternity" 2565,9911 and "Statue of Glarial"
 * 2565,9916, and the pre-update room at 2599-2608). This module answers the current copies only.
 */
final class Native950QWaterfallQuest extends Native950QuestBase {
    static final int KEY = 50, DEFINITION = 93, QUEST_VARP = 2353;

    // ---- stages (varp 2353) ----------------------------------------------------------------------------------------
    /** Almera asked the player to find Hudon; met Hudon; read the Book on Baxtorian; Golrie gave Glarial's pebble. */
    static final int STARTED = 1, MET_HUDON = 2, READ_BOOK = 3, PEBBLE = 4;
    /** Opened Glarial's tomb; entered the Waterfall Dungeon; opened the chalice chamber; all 18 runes placed. */
    static final int TOMB = 5, DUNGEON = 6, CHAMBER = 7, RUNES = 8;
    /** Glarial's amulet on her statue (the ground rose); the ashes poured into the chalice. */
    static final int STATUE = 9, COMPLETE = 10;
    /** CHAMBER flags: one bit per pillar and rune (air 0, water 1, earth 2). */
    static final int RUNE_BITS = (1 << 18) - 1;

    // ---- NPCs (dumps/npcs.txt names; pinned) ------------------------------------------------------------------------
    static final int ALMERA = 304, HUDON = 305, GOLRIE = 306;

    // ---- items --------------------------------------------------------------------------------------------------------
    static final int BOOK = 292, GNOME_KEY = 293, PEBBLE_ITEM = 294, AMULET = 295, URN = 296, URN_EMPTY = 297, DUNGEON_KEY = 298,
            MITHRIL_SEEDS = 299, ROPE = 954, WATER_RUNE = 555, AIR_RUNE = 556, EARTH_RUNE = 557, GOLD_BAR = 2357, DIAMOND = 1601;
    /** Pillar runes in bit order (Quick guide: "Use an air rune, a water rune, and an earth rune on each of the six pillars"). */
    static final int[] PILLAR_RUNES = {AIR_RUNE, WATER_RUNE, EARTH_RUNE};

    // ---- objects (the 950 map, tools/quests10/WfMapProbe.java) ------------------------------------------------------------
    static final int RAFT = 1987, BROKEN_RAFT = 1988, RIVER = 10283, ROCK = 1996, DEAD_TREE = 2020, BARREL = 2022,
            LEDGE_DOOR_WEST = 37245, LEDGE_DOOR_EAST = 37246, LEDGE_DOOR = 37247, DUNGEON_EXIT = 32711, BOOKCASE = 1989,
            GNOME_LADDER_DOWN = 5250, GNOME_LADDER_UP = 5251, KEY_CRATE = 1990, CELL_GATE = 1991, TUNNEL = 26749,
            TOMBSTONE = 1992, TOMB_LADDER = 1757, TOMB_CHEST = 33046, TOMB_COFFIN = 33066, DUNGEON_CRATE = 1999, CHAMBER_DOOR = 2002,
            PILLAR = 2004, STATUE_BAXTORIAN = 2005, STATUE_GLARIAL = 2006, STATUE_BAXTORIAN_FORM = 98545, STATUE_GLARIAL_FORM = 98546,
            CHALICE = 2014, CHALICE_FLOOR = 32569;
    /** The Light Within's statue varbit (varp 5840 bits 11-13): the statues are drawn at 0-1 (Baxtorian) / 0-2 (Glarial). */
    static final int STATUE_VARBIT = 29082;

    // ---- tiles ---------------------------------------------------------------------------------------------------------
    static final WorldTile ALMERA_TILE = new WorldTile(2522, 3498, 0), HUDON_TILE = new WorldTile(2511, 3484, 0),
            GOLRIE_TILE = new WorldTile(2579, 4461, 0);
    /** The raft (wiki pin 2509,3493); the land mound it crashes on (beside the broken raft, wiki pin 2513,3481). */
    static final WorldTile RAFT_TILE = new WorldTile(2509, 3493, 0), MOUND = new WorldTile(2512, 3480, 0);
    /** The mound's south end, from which the rope is thrown to the rock (wiki pin 2512,3468); the rock island; the ledge. */
    static final WorldTile ROCK_TILE = new WorldTile(2512, 3468, 0), ROCK_THROW = new WorldTile(2512, 3470, 0),
            ROCK_ISLAND = new WorldTile(2512, 3467, 0), DEAD_TREE_TILE = new WorldTile(2512, 3465, 0), LEDGE = new WorldTile(2511, 3463, 0),
            BARREL_TILE = new WorldTile(2512, 3463, 0);
    /** Where the river washes a player up: the bank south of the Tourist Information Centre. */
    static final WorldTile WASHED_UP = new WorldTile(2527, 3413, 0);
    static final WorldTile[] RIVER_TILES = {new WorldTile(2511, 3476, 0), new WorldTile(2512, 3475, 0), new WorldTile(2513, 3476, 0)};
    static final WorldTile[] LEDGE_DOORS = {new WorldTile(2510, 3464, 0), new WorldTile(2512, 3464, 0), new WorldTile(2511, 3464, 0)};
    static final WorldTile DUNGEON_ENTRY = new WorldTile(2575, 9861, 0), DUNGEON_EXIT_TILE = new WorldTile(2574, 9860, 0);
    static final WorldTile BOOKCASE_TILE = new WorldTile(2520, 3426, 1);
    /** The surface ladder in the maze and the RS3 dungeon's ladder (Map:Gnome Village Dungeon "Exit to Tree Gnome Village" 2598,4435.5). */
    static final WorldTile GNOME_LADDER_DOWN_TILE = new WorldTile(2533, 3155, 0), GNOME_LADDER_UP_TILE = new WorldTile(2597, 4435, 0),
            GNOME_DUNGEON_LANDING = new WorldTile(2597, 4436, 0), GNOME_SURFACE_LANDING = new WorldTile(2533, 3156, 0);
    static final WorldTile KEY_CRATE_TILE = new WorldTile(2612, 4445, 0), TUNNEL_TILE = new WorldTile(2608, 4451, 0);
    /** Golrie's cell gate (wall on the north edge of 2579,4455): outside, inside. */
    static final WorldTile[] CELL = {new WorldTile(2579, 4455, 0), new WorldTile(2579, 4455, 0), new WorldTile(2579, 4456, 0)};
    static final WorldTile TOMBSTONE_TILE = new WorldTile(2558, 3444, 0), TOMBSTONE_EXIT = new WorldTile(2557, 3444, 0),
            TOMB_LANDING = new WorldTile(2555, 9844, 0), TOMB_LADDER_TILE = new WorldTile(2556, 9844, 0),
            TOMB_CHEST_TILE = new WorldTile(2530, 9844, 0), TOMB_COFFIN_TILE = new WorldTile(2542, 9811, 0);
    static final WorldTile DUNGEON_CRATE_TILE = new WorldTile(2589, 9888, 0);
    /** The two key doors to the chamber (walls on the north edge of their tiles): {map tile, outside, inside}. */
    static final WorldTile[] DOOR_SOUTH = {new WorldTile(2568, 9893, 0), new WorldTile(2568, 9893, 0), new WorldTile(2568, 9894, 0)},
            DOOR_NORTH = {new WorldTile(2566, 9901, 0), new WorldTile(2566, 9901, 0), new WorldTile(2566, 9902, 0)};
    /** The pre-update chamber's doors: always locked here (the wiki's chamber is the western one). */
    static final WorldTile[] OLD_DOORS = {new WorldTile(2604, 9900, 0), new WorldTile(2606, 9892, 0)};
    static final WorldTile[] PILLARS = {new WorldTile(2562, 9910, 0), new WorldTile(2562, 9912, 0), new WorldTile(2562, 9914, 0),
            new WorldTile(2569, 9910, 0), new WorldTile(2569, 9912, 0), new WorldTile(2569, 9914, 0)};
    static final WorldTile STATUE_TILE = new WorldTile(2565, 9916, 0), CHALICE_TILE = new WorldTile(2565, 9911, 1),
            CHALICE_FLOOR_TILE = new WorldTile(2565, 9911, 0);
    /** The chamber's floor (an inclusive box). */
    static final int[] CHAMBER_BOX = {2561, 9903, 2570, 9917};

    /** Rewards: RS3 wiki Waterfall Quest "Rewards" (13,750 Attack and Strength XP, 2 gold bars, 2 diamonds, 40 mithril seeds). */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(GOLD_BAR, 2), new Item(DIAMOND, 2),
            new Item(MITHRIL_SEEDS, 40)).xp(Skills.ATTACK, 13750).xp(Skills.STRENGTH, 13750);

    private static final List<Native950QuestSpawns.Spawn> SPAWNS = Collections.unmodifiableList(Arrays.asList(
            // Golrie in his cell (Map:Gnome Village Dungeon pin 2579,4461, mapID 363); no table places him.
            Native950QuestSpawns.at(GOLRIE, GOLRIE_TILE.getX(), GOLRIE_TILE.getY(), 0)));

    private final Native950QWaterfallQuestTalk talk = new Native950QWaterfallQuestTalk(this);

    Native950QWaterfallQuest() { super(KEY, DEFINITION, "Waterfall Quest"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) { return rows(stage, flags); }

    /** Every (stage, flags) this quest writes (DELIVERED already removed). */
    static boolean rows(int stage, int flags) {
        if (stage == CHAMBER) return (flags & ~RUNE_BITS) == 0 && flags != RUNE_BITS;
        return stage >= 0 && stage <= COMPLETE && flags == 0;
    }
    static int bit(int pillar, int rune) { return 1 << (pillar * 3 + rune); }
    static int runesPlaced(int flags) { return Integer.bitCount(flags & RUNE_BITS); }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by speaking to Almera in her house", "north-east of the Baxtorian Falls.");
            case STARTED: return Arrays.asList("Almera's son Hudon is hunting for treasure in the river.", "She says I can use the raft behind her house to find him.");
            case MET_HUDON: return Native950QuestExchange.owns(p, BOOK)
                    ? Arrays.asList("I found the Book on Baxtorian in the tourist centre.", "I should read it.")
                    : Arrays.asList("Hudon refused to come home. Almera suggested the", "tourist centre south of the waterfall.");
            case READ_BOOK: return Arrays.asList("The book says Glarial's pebble may be with a gnome in", "the dungeon under the Tree Gnome Village.");
            case PEBBLE: return Arrays.asList("Golrie gave me Glarial's pebble. It should open her", "tombstone south-east of the Baxtorian Falls.",
                    "No weapons, armour or runes may enter her tomb.");
            case TOMB: return Arrays.asList("I opened Glarial's tomb. Her amulet should let me into", "the waterfall; her urn holds her ashes.");
            case DUNGEON: return Arrays.asList("I am inside the waterfall. A key may open the doors", "to Baxtorian's chamber.");
            case CHAMBER: return Arrays.asList("I found the chamber of the Chalice of Eternity.",
                    runesPlaced(flags) + " of 18 runes are on the six pillars (an air, water", "and earth rune on each).");
            case RUNES: return Arrays.asList("The pillars hold their runes. Glarial's statue", "might like her amulet back.");
            case STATUE: return Arrays.asList("The ground raised the chalice. I should pour", "Glarial's ashes into it before touching the treasure.");
            default:
                List<String> out = new ArrayList<>(Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "I found the Treasure of Baxtorian under the waterfall."));
                if (Native950QuestRewards.owed(p, this)) out.add("The treasure still waits in the Chalice of Eternity.");
                return out;
        }
    }

    @Override protected String owedLine(Player p) { return "Make room in your backpack, then take the treasure from the Chalice of Eternity."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(2521, 3496, 0); }

    // ================================================================================================ cache identity
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != QUEST_VARP || started() != STARTED || completed() != COMPLETE || q.points != 1)
            throw new IllegalStateException("Waterfall Quest var row changed: " + variable() + " " + started() + "-" + completed() + ", " + q.points + " QP");
        if (!"13,750 Attack XP<br>13,750 Strength XP".equals(q.text(7818))
                || !"2 gold bars<br>2 diamonds<br>40 mithril seeds<br>Access to the Waterfall Dungeon".equals(q.text(7823)))
            throw new IllegalStateException("Waterfall Quest reward text changed");
        npc(ALMERA, "Almera"); npc(HUDON, "Hudon"); npc(GOLRIE, "Golrie");
        item(BOOK, "Book on Baxtorian", "Read"); item(GNOME_KEY, "A key", null); item(PEBBLE_ITEM, "Glarial's pebble", null);
        item(AMULET, "Glarial's amulet", "Wear"); item(URN, "Glarial's urn", null); item(URN_EMPTY, "Glarial's urn", null);
        item(DUNGEON_KEY, "A key", null); item(MITHRIL_SEEDS, "Mithril seeds", null); item(ROPE, "Rope", null);
        item(WATER_RUNE, "Water rune", null); item(AIR_RUNE, "Air rune", null); item(EARTH_RUNE, "Earth rune", null);
        item(GOLD_BAR, "Gold bar", null); item(DIAMOND, "Diamond", null);
        if (ItemDefinitions.getItemDefinitions(AMULET).equipSlot != 2) throw new IllegalStateException("Glarial's amulet is no longer neck gear");
        object(RAFT, "Log raft", "Board"); object(BROKEN_RAFT, "Broken log raft", null); object(RIVER, "River", "Swim");
        object(ROCK, "Rock", "Swim to"); object(DEAD_TREE, "Dead tree", "Climb"); object(BARREL, "Barrel", "Get in");
        object(LEDGE_DOOR_WEST, "Door", "Enter"); object(LEDGE_DOOR_EAST, "Door", "Enter"); object(LEDGE_DOOR, "Door", "Enter");
        object(DUNGEON_EXIT, "Door", "Open"); object(BOOKCASE, "Bookcase", "Search"); object(GNOME_LADDER_DOWN, "Ladder", "Climb-down");
        object(GNOME_LADDER_UP, "Ladder", "Climb-up"); object(KEY_CRATE, "Crate", "Search"); object(CELL_GATE, "Gate", "Open");
        object(TUNNEL, "Tunnel", "Crawl"); object(TOMBSTONE, "Glarial's tombstone", "Read"); object(TOMB_LADDER, "Ladder", "Climb up");
        object(TOMB_CHEST, "Closed chest", "Open"); object(TOMB_COFFIN, "Glarial's tomb", "Search"); object(DUNGEON_CRATE, "Crate", "Search");
        object(CHAMBER_DOOR, "Door", "Open"); object(PILLAR, "Pillar", null); object(STATUE_BAXTORIAN_FORM, "Statue of Baxtorian", null);
        object(STATUE_GLARIAL_FORM, "Statue of Glarial", null); object(CHALICE, "Chalice of Eternity", "Take treasure"); object(CHALICE_FLOOR, null, null);
        multiloc(STATUE_GLARIAL, STATUE_VARBIT, new int[]{STATUE_GLARIAL_FORM, STATUE_GLARIAL_FORM, STATUE_GLARIAL_FORM, -1});
        multiloc(STATUE_BAXTORIAN, STATUE_VARBIT, new int[]{STATUE_BAXTORIAN_FORM, STATUE_BAXTORIAN_FORM, -1});
        ObjectDefinitions chalice = ObjectDefinitions.getObjectDefinitions(CHALICE);
        if (chalice.sizeX != 2 || chalice.sizeY != 2) throw new IllegalStateException("Chalice of Eternity is no longer 2x2");
    }
    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.name) || d.menuOptions == null || !"Talk to".equals(d.menuOptions[0]))
            throw new IllegalStateException("Waterfall Quest NPC " + id + " changed: " + d.name + " " + (d.menuOptions == null ? "" : Arrays.toString(d.menuOptions)));
    }
    private static void item(int id, String name, String option) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        boolean ok = name.equals(d.name);
        if (ok && option != null) { ok = false; if (d.inventoryOptions != null) for (String o : d.inventoryOptions) if (option.equals(o)) ok = true; }
        if (!ok) throw new IllegalStateException("Waterfall Quest item " + id + " changed: " + d.name);
    }
    private static void object(int id, String name, String option1) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        String got = d.name == null || "null".equals(d.name) ? null : d.name;
        String op = d.options == null ? null : d.options[0];
        if (!(name == null ? got == null : name.equals(got)) || !(option1 == null ? op == null || op.isEmpty() || "null".equals(op) : option1.equals(op)))
            throw new IllegalStateException("Waterfall Quest object " + id + " changed: " + d.name + " " + (d.options == null ? "" : Arrays.toString(d.options)));
    }
    private static void multiloc(int id, int varbit, int[] transforms) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d.configFileId != varbit || !Arrays.equals(d.transforms, transforms))
            throw new IllegalStateException("Waterfall Quest multiloc " + id + " changed: varbit " + d.configFileId + " " + Arrays.toString(d.transforms));
    }

    // ================================================================================================ ids and world
    @Override public int[] npcIds() { return new int[]{ALMERA, HUDON, GOLRIE}; }
    @Override public int[] objectIds() {
        return new int[]{RAFT, RIVER, ROCK, DEAD_TREE, BARREL, LEDGE_DOOR_WEST, LEDGE_DOOR_EAST, LEDGE_DOOR, DUNGEON_EXIT, BOOKCASE,
                GNOME_LADDER_DOWN, GNOME_LADDER_UP, KEY_CRATE, CELL_GATE, TUNNEL, TOMBSTONE, TOMB_LADDER, TOMB_CHEST, TOMB_COFFIN,
                DUNGEON_CRATE, CHAMBER_DOOR, PILLAR, STATUE_GLARIAL, CHALICE_FLOOR};
    }
    @Override public int[] itemIds() { return new int[]{BOOK}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }

    static boolean home(NPC n, int id, WorldTile tile, int radius) {
        if (n == null || n.getId() != id) return false;
        WorldTile h = n.getRespawnTile();
        if (h == null) h = n;
        return h.getPlane() == tile.getPlane() && Math.abs(h.getX() - tile.getX()) <= radius && Math.abs(h.getY() - tile.getY()) <= radius;
    }
    static boolean almera(NPC n) { return home(n, ALMERA, ALMERA_TILE, 4); }
    static boolean hudon(NPC n) { return home(n, HUDON, HUDON_TILE, 2); }
    static boolean golrie(NPC n) { return home(n, GOLRIE, GOLRIE_TILE, 4); }

    // ================================================================================================ NPCs
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !"Talk to".equals(label(n, option))) return false;
        if (almera(n) || golrie(n)) return true;
        return hudon(n) && valid(p) && stage(p) >= STARTED; // no pre-quest lines are documented for Hudon
    }
    private static String label(NPC n, int option) { try { return n.getNative950MenuOption(option); } catch (RuntimeException e) { return null; } }

    /** RS3 lets the player call to Hudon on his rock in the river: from the bank, or from the land mound the raft hits. */
    static final int HUDON_RANGE = 8;
    @Override public boolean reachesNpc(Player p, NPC n, int option) {
        return (option == 0 || option == 1) && hudon(n) && p != null && valid(p) && stage(p) >= STARTED && hudonInRange(p, n);
    }
    static boolean hudonInRange(Player p, NPC n) {
        return p.getPlane() == n.getPlane() && Math.abs(p.getX() - n.getX()) <= HUDON_RANGE && Math.abs(p.getY() - n.getY()) <= HUDON_RANGE;
    }
    static boolean onMound(WorldTile t) { return Native950QuestReach.inside(t, 0, 2511, 3470, 2513, 3481); }
    static boolean onRockIsland(WorldTile t) { return Native950QuestReach.inside(t, 0, 2510, 3466, 2513, 3468); }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.ready(p)) return;
        if (hudon(n) ? !hudonInRange(p, n) || !Native950QuestNpcs.visible(p, n) : !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        talk.open(p, n);
    }

    // ================================================================================================ objects
    static boolean at(WorldObject o, int id, WorldTile t) { return o != null && o.getId() == id && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean river(WorldObject o) { for (WorldTile t : RIVER_TILES) if (at(o, RIVER, t)) return true; return false; }
    static boolean ledgeDoor(WorldObject o) {
        return at(o, LEDGE_DOOR_WEST, LEDGE_DOORS[0]) || at(o, LEDGE_DOOR_EAST, LEDGE_DOORS[1]) || at(o, LEDGE_DOOR, LEDGE_DOORS[2]);
    }
    static WorldTile[] chamberDoor(WorldObject o) {
        if (at(o, CHAMBER_DOOR, DOOR_SOUTH[0])) return DOOR_SOUTH;
        if (at(o, CHAMBER_DOOR, DOOR_NORTH[0])) return DOOR_NORTH;
        return null;
    }
    static boolean oldDoor(WorldObject o) { return at(o, CHAMBER_DOOR, OLD_DOORS[0]) || at(o, CHAMBER_DOOR, OLD_DOORS[1]); }
    static int pillar(WorldObject o) { for (int i = 0; i < PILLARS.length; i++) if (at(o, PILLAR, PILLARS[i])) return i; return -1; }
    static boolean statue(WorldObject o) { return at(o, STATUE_GLARIAL, STATUE_TILE); }
    /** The plane-0 floor tile under the raised Chalice of Eternity (2014 stands on plane 1 at 2565,9911). */
    static boolean chalice(WorldObject o) { return at(o, CHALICE_FLOOR, CHALICE_FLOOR_TILE); }

    /** Every quest object this module answers, by exact placement (shared ids such as the river, ladders and doors elsewhere stay with their owners). */
    static boolean mine(WorldObject o) {
        return at(o, RAFT, RAFT_TILE) || river(o) || at(o, ROCK, ROCK_TILE) || at(o, DEAD_TREE, DEAD_TREE_TILE) || at(o, BARREL, BARREL_TILE)
                || ledgeDoor(o) || at(o, DUNGEON_EXIT, DUNGEON_EXIT_TILE) || at(o, BOOKCASE, BOOKCASE_TILE)
                || at(o, GNOME_LADDER_DOWN, GNOME_LADDER_DOWN_TILE) || at(o, GNOME_LADDER_UP, GNOME_LADDER_UP_TILE)
                || at(o, KEY_CRATE, KEY_CRATE_TILE) || at(o, CELL_GATE, CELL[0]) || at(o, TUNNEL, TUNNEL_TILE) || at(o, TOMBSTONE, TOMBSTONE_TILE)
                || at(o, TOMB_LADDER, TOMB_LADDER_TILE) || at(o, TOMB_CHEST, TOMB_CHEST_TILE) || at(o, TOMB_COFFIN, TOMB_COFFIN_TILE)
                || at(o, DUNGEON_CRATE, DUNGEON_CRATE_TILE) || chamberDoor(o) != null || oldDoor(o) || pillar(o) >= 0 || statue(o) || chalice(o);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null || option != 1) return false;
        if (pillar(o) >= 0 || statue(o)) return false; // option-less scenery: only items are used on them
        return mine(o);
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (at(o, ROCK, ROCK_TILE)) return rockStand(p);
        if (ledgeDoor(o)) return LEDGE;
        if (at(o, CELL_GATE, CELL[0])) return Native950QuestDoors.approach(p, CELL[1], CELL[2]);
        WorldTile[] d = chamberDoor(o);
        if (d != null) return Native950QuestDoors.approach(p, d[1], d[2]);
        return null;
    }
    /**
     * The rock is used from wherever the raft left the player on the land mound (Quick guide: board the raft, then "use your
     * rope on the rock"; the 950 map splits the mound at 2512,3475, so no walk to its south end exists), or from the rock
     * island once the rope took the player there.
     */
    static WorldTile rockStand(Player p) { return onRockIsland(p) ? ROCK_ISLAND : onMound(p) ? new WorldTile(p) : ROCK_THROW; }

    /** The client draws Glarial's statue (98546) on the multiloc 2006 and sends the raised chalice's own id on its tile. */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (statue(o)) return clickedId == STATUE_GLARIAL_FORM;
        if (chalice(o)) return clickedId == CHALICE;
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!Native950QuestReach.ready(p) || !Native950QuestReach.current(o) || !acceptsObject(p, o, option)) return;
        verifyCacheBindings();
        if (at(o, RAFT, RAFT_TILE)) { if (Native950QuestReach.beside(p, o)) talk.boardRaft(p); return; }
        if (river(o)) { if (Native950QuestReach.beside(p, o)) talk.washedDownstream(p); return; }
        if (at(o, ROCK, ROCK_TILE)) { swimToRock(p); return; }
        if (at(o, DEAD_TREE, DEAD_TREE_TILE)) { if (Native950QuestReach.beside(p, o)) talk.slipFromTree(p); return; }
        if (at(o, BARREL, BARREL_TILE)) { if (Native950QuestReach.beside(p, o)) talk.barrel(p); return; }
        if (ledgeDoor(o)) { if (p.matches(LEDGE)) talk.enterWaterfall(p, this); return; }
        if (at(o, DUNGEON_EXIT, DUNGEON_EXIT_TILE)) { if (Native950QuestReach.beside(p, o)) { p.sendMessage("You open the door and walk through."); p.useStairs(-1, LEDGE, 0, 1); } return; }
        if (at(o, BOOKCASE, BOOKCASE_TILE)) { searchBookcase(p, o); return; }
        if (at(o, GNOME_LADDER_DOWN, GNOME_LADDER_DOWN_TILE)) { if (Native950QuestReach.beside(p, o)) p.useStairs(828, GNOME_DUNGEON_LANDING, 1, 2); return; }
        if (at(o, GNOME_LADDER_UP, GNOME_LADDER_UP_TILE)) { if (Native950QuestReach.beside(p, o)) p.useStairs(828, GNOME_SURFACE_LANDING, 1, 2); return; }
        if (at(o, KEY_CRATE, KEY_CRATE_TILE)) { searchKeyCrate(p, o); return; }
        if (at(o, CELL_GATE, CELL[0])) { talk.cellGate(p, o); return; }
        if (at(o, TUNNEL, TUNNEL_TILE)) { if (Native950QuestReach.beside(p, o)) p.sendMessage("You don't want to start crawling around in tunnels unless you know where you're going!"); return; }
        if (at(o, TOMBSTONE, TOMBSTONE_TILE)) { if (Native950QuestReach.beside(p, o)) talk.readTombstone(p, o); return; }
        if (at(o, TOMB_LADDER, TOMB_LADDER_TILE)) { if (Native950QuestReach.beside(p, o)) p.useStairs(828, TOMBSTONE_EXIT, 1, 2); return; }
        if (at(o, TOMB_CHEST, TOMB_CHEST_TILE)) { searchChest(p, o); return; }
        if (at(o, TOMB_COFFIN, TOMB_COFFIN_TILE)) { searchCoffin(p, o); return; }
        if (at(o, DUNGEON_CRATE, DUNGEON_CRATE_TILE)) { searchDungeonCrate(p, o); return; }
        WorldTile[] d = chamberDoor(o);
        if (d != null) { openChamberDoor(p, o, d); return; }
        if (oldDoor(o)) { if (Native950QuestReach.beside(p, o)) p.sendMessage("The door is locked."); return; }
        if (chalice(o)) takeTreasure(p, o);
    }

    // ---- items on objects ----------------------------------------------------------------------------------------------
    /** The quest's own scenery answers any item (pitfall 8): the rope, the key, the pebble, runes, the amulet and the urn. */
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null || o == null) return false;
        if (at(o, GNOME_LADDER_DOWN, GNOME_LADDER_DOWN_TILE) || at(o, GNOME_LADDER_UP, GNOME_LADDER_UP_TILE) || at(o, TOMB_LADDER, TOMB_LADDER_TILE)
                || at(o, TUNNEL, TUNNEL_TILE) || at(o, BOOKCASE, BOOKCASE_TILE) || at(o, DUNGEON_EXIT, DUNGEON_EXIT_TILE) || river(o)) return false;
        return mine(o);
    }
    @Override public WorldTile approachItem(Player p, WorldObject o, int itemId) {
        if (at(o, ROCK, ROCK_TILE)) return rockStand(p);
        if (ledgeDoor(o)) return LEDGE;
        if (at(o, CELL_GATE, CELL[0])) return Native950QuestDoors.approach(p, CELL[1], CELL[2]);
        WorldTile[] d = chamberDoor(o);
        if (d != null) return Native950QuestDoors.approach(p, d[1], d[2]);
        return null;
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || !Native950QuestReach.ready(p) || !Native950QuestReach.current(o)) return;
        boolean placed = at(o, ROCK, ROCK_TILE) ? p.matches(rockStand(p)) : ledgeDoor(o) ? p.matches(LEDGE)
                : at(o, CELL_GATE, CELL[0]) ? Native950QuestDoors.other(p, CELL[1], CELL[2]) != null
                : chamberDoor(o) != null ? Native950QuestDoors.other(p, chamberDoor(o)[1], chamberDoor(o)[2]) != null
                : Native950QuestReach.beside(p, o);
        if (!placed) return;
        verifyCacheBindings();
        if (itemId == ROPE && at(o, ROCK, ROCK_TILE)) { ropeOnRock(p); return; }
        if (itemId == ROPE && at(o, DEAD_TREE, DEAD_TREE_TILE)) { talk.ropeOnTree(p); return; }
        if (itemId == PEBBLE_ITEM && at(o, TOMBSTONE, TOMBSTONE_TILE)) { talk.pebbleOnTombstone(p, this); return; }
        if (itemId == GNOME_KEY && at(o, CELL_GATE, CELL[0])) { keyOnCellGate(p, o); return; }
        if (itemId == DUNGEON_KEY && chamberDoor(o) != null) { keyOnChamberDoor(p, o, chamberDoor(o)); return; }
        if (oldDoor(o)) { p.sendMessage("The door is locked."); return; }
        int pillar = pillar(o);
        if (pillar >= 0) { runeOnPillar(p, slot, itemId, pillar, o); return; }
        if (itemId == AMULET && statue(o)) { amuletOnStatue(p, slot, o); return; }
        if (itemId == URN && chalice(o)) { urnOnChalice(p, slot, o); return; }
        p.sendMessage("Nothing interesting happens.");
    }

    // ================================================================================================ items
    @Override public boolean handlesItem(Player p, int id, String option) { return id == BOOK && "Read".equals(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        talk.readBook(p);
    }
    /** Transcript-less step "Read the book": reading it at {@link #MET_HUDON} is what lets the gnome's crate give its key. */
    void bookRead(Player p) { if (at(p, MET_HUDON) && p.getInventory().containsItem(BOOK, 1)) set(p, READ_BOOK, 0); }

    // ================================================================================================ the falls
    /** "Trying to swim to the rock": washed downstream from the mound; "You don't see that being any help." once across. */
    private void swimToRock(Player p) {
        if (onRockIsland(p) && p.matches(ROCK_ISLAND)) { p.sendMessage("You don't see that being any help."); return; }
        if (onMound(p)) talk.washedDownstream(p);
    }
    /**
     * Quick guide: "Use your rope on the rock situated on the bank to the south (do not click 'swim to rock')". The wiki
     * quotes no message for the throw; the player pulls themself across to the rock island. The rope is kept (the Quick
     * guide's final part needs one rope for the rock and the tree).
     */
    private void ropeOnRock(Player p) {
        if (onRockIsland(p)) { p.sendMessage("You don't see that being any help."); return; }
        if (!onMound(p)) return;
        p.useStairs(-1, ROCK_ISLAND, 1, 2);
    }

    // ================================================================================================ the tourist centre
    /** Transcript "Searching a bookcase upstairs"; the Quick guide: no book until Hudon was found. */
    private void searchBookcase(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the bookcase...");
        if (!valid(p) || stage(p) < MET_HUDON || Native950QuestExchange.owns(p, BOOK)) { p.sendMessage("You find nothing of interest."); return; }
        long word = word(p);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BOOK, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && word(p) == word && !Native950QuestExchange.owns(p, BOOK), () -> { }))
            p.sendMessage("You find a book named 'Book on Baxtorian'");
        else noRoom(p);
    }
    static void noRoom(Player p) { if (p.getInventory().getFreeSlots() == 0) p.sendMessage("You don't have enough space in your backpack."); }

    // ================================================================================================ the Gnome Village Dungeon
    /** Transcript "Searching the crate with the key"; Quick guide: "must read book in order to find key". */
    private void searchKeyCrate(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the crate...");
        if (!valid(p) || stage(p) < READ_BOOK || Native950QuestExchange.owns(p, GNOME_KEY)) { p.sendMessage("You find nothing of interest."); return; }
        long word = word(p);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GNOME_KEY, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && word(p) == word && !Native950QuestExchange.owns(p, GNOME_KEY), () -> { }))
            p.sendMessage("and find a large key.");
        else noRoom(p);
    }
    /** Transcript "Opening the gate to Golrie with the key": the key lets the holder into the cell (it is not used up). */
    private void keyOnCellGate(Player p, WorldObject o) {
        if (p.matches(CELL[2])) { Native950QuestDoors.pass(p, o, CELL[1], CELL[2], null, null); return; }
        p.sendMessage("The key fits the gate.");
        p.sendMessage("You open the gate and walk through.");
        Native950QuestDoors.pass(p, o, CELL[1], CELL[2], null, null);
    }
    /** Golrie hands over the pebble (taking the key when the player has it): the {@link #READ_BOOK} -&gt; {@link #PEBBLE} step. */
    boolean takePebble(Player p, NPC golrie) {
        boolean first = at(p, READ_BOOK);
        if (!first && !(valid(p) && stage(p) >= PEBBLE && !Native950QuestExchange.owns(p, PEBBLE_ITEM))) return false;
        boolean key = p.getInventory().containsItem(GNOME_KEY, 1);
        long word = word(p);
        boolean done = Native950QuestExchange.exchange(p, key ? new Item[]{new Item(GNOME_KEY, 1)} : new Item[0], new Item[]{new Item(PEBBLE_ITEM, 1)},
                () -> word(p), () -> Native950QuestReach.nearNpc(p, golrie) && word(p) == word && !Native950QuestExchange.owns(p, PEBBLE_ITEM),
                () -> { if (first) set(p, PEBBLE, 0); });
        if (!done) { noRoom(p); return false; }
        if (key) p.sendMessage("You give Golrie the key.");
        return true;
    }

    // ================================================================================================ Glarial's tomb
    /**
     * RS3 wiki Glarial's Tomb, "Restricted items": weapons, armour, ranged ammunition, runes and rune/wicked pouches, summoning
     * pouches and scrolls, the listed armour/ammunition crafting supplies, a dwarf multicannon and opened clue scrolls, in the
     * backpack or worn. APPROXIMATED as cache facts: a weapon, off-hand or ammunition equip slot, an armour rating (param 2870),
     * a summoning pouch or scroll definition, and the item names the wiki lists. Jewellery, clothing, food, potions and coins pass.
     */
    static boolean restricted(int id) {
        ItemDefinitions d;
        try { d = Native950CacheItems.definition(id); } catch (RuntimeException e) { return false; }
        if (d == null) return false;
        if (d.equipSlot == 3 || d.equipSlot == 5 || d.equipSlot == 13) return true;
        if (d.getCSOpcode(Native950CombatUnits.PARAM_ARMOUR, 0) > 0) return true;
        if (Native950Familiars.profile(id) != null || Native950FamiliarSpecials.isScroll(id)) return true;
        String n = d.name == null ? "" : d.name.toLowerCase();
        if (n.endsWith(" rune") || n.contains("rune pouch") || n.equals("wicked pouch")) return true;
        if (n.equals("knife") || n.equals("needle") || n.equals("thread") || n.equals("ball of wool") || n.contains("leather") || n.endsWith("nails")
                || n.equals("feather") || n.equals("headless arrow") || n.equals("arrow shaft") || n.endsWith("arrowheads")
                || n.equals("bow string") || n.equals("crossbow string") || n.endsWith("crossbow stock") || n.endsWith(" limbs")
                || n.contains("cannon") || n.startsWith("clue scroll")) return true;
        if ((n.equals("logs") || n.endsWith(" logs")) && !n.equals("blisterwood logs")) return true;
        return n.endsWith("bow (u)") || n.endsWith("shortbow (u)") || n.endsWith("longbow (u)");
    }
    /** True when the player carries or wears a restricted item. */
    static boolean carriesRestricted(Player p) {
        for (Item i : p.getInventory().getItems().getItems()) if (i != null && restricted(i.getId())) return true;
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && restricted(i.getId())) return true;
        return false;
    }
    static boolean hasFamiliar(Player p) { return Native950Familiars.activeNpc(p) != null || p.getFamiliar() != null; }
    /** Opening the tomb the first time is the {@link #PEBBLE} -&gt; {@link #TOMB} step. */
    void tombEntered(Player p) { if (at(p, PEBBLE)) set(p, TOMB, 0); }

    /** Transcript "Searching the closed chest": an amulet whenever none is in the backpack (the wiki's drop trick). */
    private void searchChest(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (!valid(p) || stage(p) < PEBBLE || p.getInventory().containsItem(AMULET, 1)) { p.sendMessage("You search the chest but find nothing."); return; }
        long word = word(p);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(AMULET, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && word(p) == word && !p.getInventory().containsItem(AMULET, 1), () -> { }))
            p.sendMessage("You search the chest and find a small amulet.");
        else noRoom(p);
    }
    /** Transcript "Searching Glarial's tomb": the urn until it has been poured into the chalice. */
    private void searchCoffin(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the coffin");
        if (!valid(p) || stage(p) < PEBBLE || stage(p) >= COMPLETE || Native950QuestExchange.owns(p, URN)) {
            p.sendMessage("You find nothing of interest.");
            p.sendMessage("You close the coffin.");
            return;
        }
        long word = word(p);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(URN, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && word(p) == word && !Native950QuestExchange.owns(p, URN), () -> { })) {
            p.sendMessage("Inside you find an urn full of ashes.");
            p.sendMessage("You take the urn and close the coffin.");
        } else noRoom(p);
    }

    // ================================================================================================ the Waterfall Dungeon
    static boolean hasAmulet(Player p) { return p.getInventory().containsItem(AMULET, 1) || p.getEquipment().getAmuletId() == AMULET; }
    /** The first walk through the waterfall door is the {@link #TOMB} -&gt; {@link #DUNGEON} step. */
    void dungeonEntered(Player p) { if (at(p, TOMB)) set(p, DUNGEON, 0); }

    /** Transcript "Searching the crate with the key" (Waterfall Dungeon). */
    private void searchDungeonCrate(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        p.sendMessage("You search the crate");
        if (!valid(p) || stage(p) < DUNGEON || Native950QuestExchange.owns(p, DUNGEON_KEY)) { p.sendMessage("You find nothing of interest."); return; }
        long word = word(p);
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DUNGEON_KEY, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && word(p) == word && !Native950QuestExchange.owns(p, DUNGEON_KEY), () -> { }))
            p.sendMessage("and find a large key");
        else noRoom(p);
    }
    /** Transcript "Attempting to enter the chamber with the chalice": locked from outside; the way back out is not. */
    private void openChamberDoor(Player p, WorldObject o, WorldTile[] d) {
        if (p.matches(d[2])) { p.sendMessage("You open the door and walk through."); Native950QuestDoors.pass(p, o, d[1], d[2], null, null); return; }
        if (p.matches(d[1])) p.sendMessage("The door is locked.");
    }
    /** Transcript "Using the key on the door to the chamber with the chalice"; the second door opens the chamber ({@link #CHAMBER}). */
    private void keyOnChamberDoor(Player p, WorldObject o, WorldTile[] d) {
        boolean inward = p.matches(d[1]);
        p.sendMessage("You open the door and walk through.");
        if (Native950QuestDoors.pass(p, o, d[1], d[2], null, null) && inward && d == DOOR_NORTH && at(p, DUNGEON)) set(p, CHAMBER, 0);
    }

    /** Transcript "Placing an air, water or earth rune on a pillar" / "Attempting to place an already-placed rune". */
    private void runeOnPillar(Player p, int slot, int itemId, int pillar, WorldObject o) {
        int rune = -1;
        for (int r = 0; r < PILLAR_RUNES.length; r++) if (PILLAR_RUNES[r] == itemId) rune = r;
        int s = valid(p) ? stage(p) : -1;
        if (rune < 0 || s < CHAMBER || s >= COMPLETE) { p.sendMessage("Nothing interesting happens."); return; }
        int flags = questFlags(p);
        if (s > CHAMBER || (flags & bit(pillar, rune)) != 0) {
            p.sendMessage("Nothing interesting happens.");
            p.sendMessage("You remember putting that type of rune there.");
            return;
        }
        int next = flags | bit(pillar, rune);
        int nextStage = next == RUNE_BITS ? RUNES : CHAMBER, nextFlags = next == RUNE_BITS ? 0 : next;
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(itemId, 1)}, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, CHAMBER) && questFlags(p) == flags, () -> set(p, nextStage, nextFlags));
        if (!done) return;
        p.sendMessage("You place the rune on the stand.");
        p.sendMessage("The rune stone disappears in a puff of smoke.");
    }

    /** Transcript "Using Glarial's amulet on the Statue of Glarial" (before and after the runes). */
    private void amuletOnStatue(Player p, int slot, WorldObject o) {
        int s = valid(p) ? stage(p) : -1;
        if (s == CHAMBER) { talk.statueFlood(p); return; }
        if (s != RUNES) { p.sendMessage("Nothing interesting happens."); return; }
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, AMULET, new Item[0], () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, RUNES), () -> set(p, STATUE, 0));
        if (!done) return;
        p.sendMessage("You place the amulet around the neck of the statue.");
        p.sendMessage("You hear a loud rumble from beneath...");
        p.sendMessage("The ground raises up before you!");
    }

    /**
     * Transcript "Attempting to take the treasure ... without having poured Glarial's ashes": the cavern floods. After the
     * amulet went onto the statue ({@link #STATUE}) the flood also takes it back down to {@link #RUNES} (Quick guide: "you
     * will ... have to get the amulet back from the chest under Glarial's tombstone"). After the quest the chalice only
     * holds ashes, unless the treasure is still owed (full backpack or locked XP at the urn), which it then hands over.
     */
    private void takeTreasure(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        int s = valid(p) ? stage(p) : -1;
        if (s >= COMPLETE) {
            if (Native950QuestRewards.owed(p, this)) {
                if (Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.beside(p, o))) treasureLines(p);
            } else p.sendMessage("The chalice only contains some old ashes.");
            return;
        }
        if (s == STATUE) set(p, RUNES, 0);
        talk.chaliceFlood(p);
    }

    /** Free slots the treasure needs beside the urn's own slot: two gold bars, two diamonds and (unless already held) the seeds. */
    static int treasureRoom(Player p) { return 4 + (p.getInventory().containsItem(MITHRIL_SEEDS, 1) ? 0 : 1); }

    /**
     * Transcript "Pouring Glarial's ashes into the chalice": the urn is emptied (Glarial's urn (empty), RS3 wiki) and the
     * quest completes; the treasure is handed over in the same step. Wiki: "if your inventory is full, you will need to clear
     * out 5 inventory spaces and use the urn on the chalice again" - nothing is used up until there is room. If the hand-over
     * still fails afterwards (locked XP, a controller veto), the treasure is owed and the chalice's "Take treasure" gives it.
     */
    private void urnOnChalice(Player p, int slot, WorldObject o) {
        int s = valid(p) ? stage(p) : -1;
        if (s != STATUE) { p.sendMessage("Nothing interesting happens."); return; }
        if (p.getInventory().getFreeSlots() < treasureRoom(p)) {
            p.sendMessage("You need " + treasureRoom(p) + " free backpack spaces to carry the treasure."); // APPROXIMATED: the wiki quotes no line
            return;
        }
        boolean poured = Native950QuestExchange.exchangeSlot(p, slot, URN, new Item[]{new Item(URN_EMPTY, 1)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STATUE), () -> set(p, COMPLETE, 0));
        if (!poured) return;
        p.sendMessage("You carefully pour the ashes into the chalice");
        p.sendMessage("as you remove the Treasure of Baxtorian.");
        p.sendMessage("The chalice remains standing.");
        if (Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.beside(p, o))) treasureLines(p);
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
    }
    private static void treasureLines(Player p) {
        p.sendMessage("Inside you find a mithril case");
        p.sendMessage("containing 40 seeds,");
        p.sendMessage("two diamonds and two gold bars.");
    }

    // ================================================================================================ washing out
    /** Every way into the river ends on the bank south of the tourist centre. */
    static void washUp(Player p) { p.useStairs(-1, WASHED_UP, 1, 2); }
    static void ouch(Player p) { p.setNextForceTalk(new ForceTalk("Ouch!")); }
    static boolean inChamber(WorldTile t) { return Native950QuestReach.inside(t, 0, CHAMBER_BOX[0], CHAMBER_BOX[1], CHAMBER_BOX[2], CHAMBER_BOX[3]); }
}
